package com.example.geolearn.ui

import app.cash.turbine.test
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.game.Round
import com.example.geolearn.domain.game.Scoring
import com.example.geolearn.domain.game.buildClues
import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.model.GameMode
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.testing.FakeCountryRepository
import com.example.geolearn.testing.FakeGameRepository
import com.example.geolearn.testing.FakePreferencesRepository
import com.example.geolearn.testing.country
import com.example.geolearn.testing.sampleWeather
import com.example.geolearn.ui.game.GameStatus
import com.example.geolearn.ui.game.GameUiState
import com.example.geolearn.ui.game.GameViewModel
import com.example.geolearn.ui.game.GuessNotice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The ViewModel's own job: reacting to the atlas arriving, turning typed text into a guess, and
 * deciding whether a move is saved as progress or recorded as a result. The rules of the round
 * itself are covered in RoundTest.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private val portugal = country("PT", commonName = "Portugal")
    private val spain = country("ES", commonName = "Spain")
    private val ivoryCoast =
        country("CI", commonName = "Côte d'Ivoire", alternateNames = listOf("Ivory Coast"))

    private val atlas = FakeCountryRepository(listOf(portugal, spain, ivoryCoast))
    private val game = FakeGameRepository()
    private val preferences = FakePreferencesRepository()

    @Before
    fun setUp() {
        // Unconfined rather than a hand-rolled dispatcher: `runTest` rejects a scheduler it did
        // not create, and nothing here depends on delaying a coroutine.
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun roundOn(target: Country, mode: GameMode = GameMode.DAILY) = Round(
        mode = mode,
        epochDay = 20_673,
        target = target,
        clues = buildClues(target, sampleWeather, neighbours = emptyList()),
    )

    private fun viewModel(): GameViewModel {
        game.dailyResult = AppResult.Success(roundOn(portugal))
        return GameViewModel(game, atlas, preferences)
    }

    // --- Starting up --------------------------------------------------------------------------

    @Test
    fun `the daily round starts as soon as the atlas has countries in it`() = runTest {
        val model = viewModel()

        assertEquals(GameStatus.Playing, model.state.value.status)
        assertEquals("PT", model.state.value.round?.target?.alpha2)
        assertEquals(1, game.dailyCalls)
    }

    @Test
    fun `nothing starts while the atlas is still empty`() = runTest {
        val empty = FakeCountryRepository()
        game.dailyResult = AppResult.Success(roundOn(portugal))

        val model = GameViewModel(game, empty, preferences)

        assertEquals(GameStatus.Idle, model.state.value.status)
        assertEquals(0, game.dailyCalls)

        // ...and it starts by itself the moment the sync lands.
        empty.setCountries(listOf(portugal))
        assertEquals(GameStatus.Playing, model.state.value.status)
        assertEquals(1, game.dailyCalls)
    }

    @Test
    fun `a later sync does not restart a round in progress`() = runTest {
        val model = viewModel()
        model.revealNextClue()

        atlas.setCountries(listOf(portugal, spain))

        assertEquals(1, game.dailyCalls)
        assertEquals(2, model.state.value.round?.cluesRevealed)
    }

    @Test
    fun `a failure to draw a round is reported and can be retried`() = runTest {
        game.dailyResult = AppResult.Failure(AppError.NoCachedData)
        val model = GameViewModel(game, atlas, preferences)

        assertEquals(GameStatus.Failed(AppError.NoCachedData), model.state.value.status)
        assertNull(model.state.value.round)

        game.dailyResult = AppResult.Success(roundOn(portugal))
        model.startDaily()

        assertEquals(GameStatus.Playing, model.state.value.status)
    }

    // --- Typing a guess -----------------------------------------------------------------------

    @Test
    fun `typing offers suggestions and picking one fills the field`() = runTest {
        val model = viewModel()

        model.onQueryChange("spa")
        assertEquals(listOf("Spain"), model.state.value.suggestions.map { it.commonName })

        model.onSuggestionSelected(spain)
        assertEquals("Spain", model.state.value.query)
        assertEquals(spain, model.state.value.selection)
        assertTrue(model.state.value.suggestions.isEmpty())
    }

    @Test
    fun `a typed name with the accents left off is still accepted`() = runTest {
        val model = viewModel()

        model.onQueryChange("cote divoire")
        model.submitGuess()

        assertNull(model.state.value.notice)
        assertEquals(listOf("CI"), model.state.value.round?.wrongGuesses)
    }

    @Test
    fun `a name that means nothing is refused without costing an attempt`() = runTest {
        val model = viewModel()

        model.onQueryChange("Atlantis")
        model.submitGuess()

        assertEquals(GuessNotice.NO_MATCH, model.state.value.notice)
        assertEquals(0, model.state.value.round?.attempts)
        assertTrue(game.savedProgress.isEmpty())
    }

    @Test
    fun `guessing the same wrong country twice is refused without costing an attempt`() =
        runTest {
            val model = viewModel()
            model.onQueryChange("Spain")
            model.submitGuess()
            assertEquals(1, model.state.value.round?.attempts)

            model.onQueryChange("Spain")
            model.submitGuess()

            assertEquals(GuessNotice.ALREADY_GUESSED, model.state.value.notice)
            assertEquals(1, model.state.value.round?.attempts)
        }

    @Test
    fun `editing the query clears the last complaint`() = runTest {
        val model = viewModel()
        model.onQueryChange("Atlantis")
        model.submitGuess()

        model.onQueryChange("Atlanti")

        assertNull(model.state.value.notice)
    }

    // --- Moves and persistence ------------------------------------------------------------

    @Test
    fun `a wrong guess is saved as progress, not as a result`() = runTest {
        val model = viewModel()

        model.onQueryChange("Spain")
        model.submitGuess()

        assertEquals(listOf("ES"), game.savedProgress.single().wrongGuesses)
        assertTrue(game.recordedResults.isEmpty())
    }

    @Test
    fun `a wrong guess is shown back by name rather than by code`() = runTest {
        val model = viewModel()

        model.onQueryChange("Spain")
        model.submitGuess()

        assertEquals(listOf("Spain"), model.state.value.ruledOut.map { it.commonName })
    }

    @Test
    fun `revealing a clue is saved as progress`() = runTest {
        val model = viewModel()

        model.revealNextClue()

        assertEquals(2, game.savedProgress.single().cluesRevealed)
    }

    @Test
    fun `a right guess ends the round and is recorded once`() = runTest {
        val model = viewModel()

        model.onQueryChange("Portugal")
        model.submitGuess()

        val round = requireNotNull(model.state.value.round)
        assertTrue(round.isSolved)
        assertEquals(Scoring.BASE_SCORE, round.outcome.score)
        assertEquals(1, game.recordedResults.size)
        assertTrue(game.savedProgress.isEmpty())
    }

    @Test
    fun `a finished round ignores further guesses`() = runTest {
        val model = viewModel()
        model.onQueryChange("Portugal")
        model.submitGuess()

        model.onQueryChange("Spain")
        model.submitGuess()
        model.revealNextClue()
        model.giveUp()

        assertEquals(1, game.recordedResults.size)
        assertEquals(0, model.state.value.round?.attempts)
    }

    @Test
    fun `giving up records the round`() = runTest {
        val model = viewModel()

        model.giveUp()

        assertFalse(game.recordedResults.single().isSolved)
    }

    // --- Practice -----------------------------------------------------------------------------

    @Test
    fun `practice avoids the country the daily round is already using`() = runTest {
        val model = viewModel()
        game.practiceResult = AppResult.Success(roundOn(spain, GameMode.PRACTICE))

        model.startPractice()

        assertEquals(setOf("PT"), game.practiceExclusions.single())
        assertEquals(GameMode.PRACTICE, model.state.value.round?.mode)
    }

    @Test
    fun `each practice round adds to the list the next one avoids`() = runTest {
        val model = viewModel()
        game.practiceResult = AppResult.Success(roundOn(spain, GameMode.PRACTICE))
        model.startPractice()

        game.practiceResult = AppResult.Success(roundOn(ivoryCoast, GameMode.PRACTICE))
        model.startPractice()

        assertEquals(setOf("PT", "ES"), game.practiceExclusions.last())
    }

    @Test
    fun `starting a new round drops the old one instead of leaving it on screen`() = runTest {
        val model = viewModel()
        game.practiceResult = AppResult.Failure(AppError.Network())

        model.startPractice()

        assertNull(model.state.value.round)
        assertTrue(model.state.value.status is GameStatus.Failed)
    }

    @Test
    fun `the guess field is emptied between rounds`() = runTest {
        val model = viewModel()
        model.onQueryChange("Spa")
        game.practiceResult = AppResult.Success(roundOn(spain, GameMode.PRACTICE))

        model.startPractice()

        assertEquals(GameUiState(status = GameStatus.Playing, round = model.state.value.round), model.state.value)
    }

    // --- Units --------------------------------------------------------------------------------

    @Test
    fun `the saved unit choice is in the state before the first round is drawn`() = runTest {
        preferences.setMeasurementSystem(MeasurementSystem.IMPERIAL)

        val model = viewModel()

        assertEquals(MeasurementSystem.IMPERIAL, model.state.value.units)
    }

    @Test
    fun `changing units in settings reaches a round already on screen`() = runTest {
        val model = viewModel()
        assertEquals(MeasurementSystem.METRIC, model.state.value.units)

        preferences.setMeasurementSystem(MeasurementSystem.IMPERIAL)

        assertEquals(MeasurementSystem.IMPERIAL, model.state.value.units)
    }

    @Test
    fun `starting a new round does not throw the unit choice away`() = runTest {
        preferences.setMeasurementSystem(MeasurementSystem.IMPERIAL)
        val model = viewModel()
        game.practiceResult = AppResult.Success(roundOn(spain, GameMode.PRACTICE))

        model.startPractice()

        assertEquals(MeasurementSystem.IMPERIAL, model.state.value.units)
    }

    @Test
    fun `state changes reach collectors`() = runTest {
        val model = viewModel()

        model.state.test {
            assertEquals(1, awaitItem().round?.cluesRevealed)
            model.revealNextClue()
            assertEquals(2, awaitItem().round?.cluesRevealed)
        }
    }
}
