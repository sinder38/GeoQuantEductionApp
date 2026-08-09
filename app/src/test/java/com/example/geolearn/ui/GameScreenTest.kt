package com.example.geolearn.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.geolearn.core.result.AppError
import com.example.geolearn.domain.game.Round
import com.example.geolearn.domain.game.RoundOutcome
import com.example.geolearn.domain.game.buildClues
import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.model.GameMode
import com.example.geolearn.testing.country
import com.example.geolearn.testing.sampleWeather
import com.example.geolearn.ui.game.GUESS_FIELD_TAG
import com.example.geolearn.ui.game.GameActions
import com.example.geolearn.ui.game.GameScreenContent
import com.example.geolearn.ui.game.GameStatus
import com.example.geolearn.ui.game.GameUiState
import com.example.geolearn.ui.game.GuessNotice
import com.example.geolearn.ui.theme.GeoLearnTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Drives the stateless screen body directly, which is why no Hilt graph or database is needed:
 * every state the player can encounter is just an argument.
 *
 * The tall qualifier gives the lazy list room to compose the whole round; on a normal phone
 * height the later cards would simply not exist yet and the assertions would be meaningless.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1800dp")
class GameScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val portugal = country("PT", commonName = "Portugal", region = "Europe")
    private val spain = country("ES", commonName = "Spain")

    private fun round(
        target: Country = portugal,
        cluesRevealed: Int = 1,
        attempts: Int = 0,
        wrongGuesses: List<String> = emptyList(),
        outcome: RoundOutcome = RoundOutcome.InProgress,
        mode: GameMode = GameMode.DAILY,
    ) = Round(
        mode = mode,
        epochDay = 20_673,
        target = target,
        clues = buildClues(target, sampleWeather, neighbours = listOf("Spain")),
        cluesRevealed = cluesRevealed,
        attempts = attempts,
        wrongGuesses = wrongGuesses,
        outcome = outcome,
    )

    private fun setContent(
        uiState: GameUiState,
        atlasState: AtlasState = AtlasState.Ready(245),
        actions: GameActions = GameActions(),
    ) {
        composeRule.setContent {
            GeoLearnTheme {
                GameScreenContent(atlasState = atlasState, uiState = uiState, actions = actions)
            }
        }
    }

    private fun playing(round: Round, block: GameUiState.() -> GameUiState = { this }) =
        GameUiState(status = GameStatus.Playing, round = round).block()

    // --- Loading and failure ------------------------------------------------------------------

    @Test
    fun `shows progress while the atlas downloads`() {
        setContent(GameUiState(), atlasState = AtlasState.Syncing)

        composeRule.onNodeWithText("Downloading the atlas…").assertIsDisplayed()
    }

    @Test
    fun `shows a different message once the atlas is in and the round is being dealt`() {
        setContent(GameUiState(status = GameStatus.Loading))

        composeRule.onNodeWithText("Reading the weather…").assertIsDisplayed()
    }

    @Test
    fun `offers retry on a recoverable failure`() {
        var retries = 0
        setContent(
            GameUiState(),
            atlasState = AtlasState.Failed(AppError.Network()),
            actions = GameActions(onRetryAtlas = { retries++ }),
        )

        composeRule.onNodeWithText("No connection. Check your network and try again.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(1, retries)
    }

    @Test
    fun `a missing api key explains the fix and offers no retry`() {
        // Retrying cannot help: the key is compiled in, so this needs a rebuild.
        setContent(GameUiState(), atlasState = AtlasState.Failed(AppError.MissingApiKey))

        composeRule.onNodeWithText("API key required").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertDoesNotExist()
    }

    @Test
    fun `a broken atlas is reported ahead of a failed round`() {
        setContent(
            GameUiState(status = GameStatus.Failed(AppError.NoCachedData)),
            atlasState = AtlasState.Failed(AppError.MissingApiKey),
        )

        composeRule.onNodeWithText("API key required").assertIsDisplayed()
    }

    // --- Playing ------------------------------------------------------------------------------

    @Test
    fun `a fresh round shows one clue, the full score and nothing that gives the answer away`() {
        setContent(playing(round()))

        composeRule.onNodeWithText("Today's mystery country").assertIsDisplayed()
        composeRule.onNodeWithText("Worth 100 pts").assertIsDisplayed()
        composeRule.onNodeWithText("Clue 1 of 7 · 5 guesses left").assertIsDisplayed()

        composeRule.onNodeWithText("Live weather in the capital").assertIsDisplayed()
        composeRule.onNodeWithText("Where in the world").assertDoesNotExist()
        composeRule.onNodeWithText("The flag").assertDoesNotExist()
        composeRule.onNodeWithText("Portugal").assertDoesNotExist()
    }

    @Test
    fun `the live weather clue reads out the conditions at the capital`() {
        setContent(playing(round()))

        composeRule.onNodeWithText("21°C, Clear sky").assertIsDisplayed()
        composeRule.onNodeWithText("Feels like 20°C · wind 9 km/h · humidity 62%")
            .assertIsDisplayed()
        composeRule.onNodeWithText("It is 15:00 there right now").assertIsDisplayed()
        composeRule.onNodeWithText("Lisbon").assertDoesNotExist()
    }

    @Test
    fun `paying for clues shows them and lowers what the round is worth`() {
        setContent(playing(round(cluesRevealed = 3, attempts = 1)))

        composeRule.onNodeWithText("Where in the world").assertIsDisplayed()
        composeRule.onNodeWithText("How big").assertIsDisplayed()
        composeRule.onNodeWithText("Money and language").assertDoesNotExist()
        // 100 less two clues at 8 and one wrong guess at 10.
        composeRule.onNodeWithText("Worth 74 pts").assertIsDisplayed()
        composeRule.onNodeWithText("Clue 3 of 7 · 4 guesses left").assertIsDisplayed()
    }

    @Test
    fun `the reveal button names its price`() {
        var reveals = 0
        setContent(playing(round()), actions = GameActions(onRevealClue = { reveals++ }))

        composeRule.onNodeWithText("Another clue (−8)").performClick()

        assertEquals(1, reveals)
    }

    @Test
    fun `there is nothing left to buy once every clue is out`() {
        setContent(playing(round(cluesRevealed = 7)))

        composeRule.onNodeWithText("Another clue (−8)").assertDoesNotExist()
        composeRule.onNodeWithText("Every clue is on the table.").assertIsDisplayed()
        // The round is not over though, so guessing is still on offer.
        composeRule.onNodeWithText("Guess").assertIsDisplayed()
    }

    @Test
    fun `wrong guesses are listed by name`() {
        setContent(
            playing(round(attempts = 1, wrongGuesses = listOf("ES")))
                .copy(ruledOut = listOf(spain)),
        )

        composeRule.onNodeWithText("Ruled out: Spain").assertIsDisplayed()
    }

    @Test
    fun `a complaint about the guess is shown under the field`() {
        setContent(playing(round()).copy(query = "Atlantis", notice = GuessNotice.NO_MATCH))

        composeRule.onNodeWithText("No country by that name. Pick one from the list.")
            .assertIsDisplayed()
    }

    // --- Guess input ---------------------------------------------------------------------------

    @Test
    fun `typing is reported`() {
        var typed: String? = null
        setContent(playing(round()), actions = GameActions(onQueryChange = { typed = it }))

        composeRule.onNodeWithTag(GUESS_FIELD_TAG).performTextInput("Spain")

        assertEquals("Spain", typed)
    }

    @Test
    fun `a suggestion can be picked instead of typed out`() {
        var picked: Country? = null
        setContent(
            playing(round()).copy(query = "spa", suggestions = listOf(spain)),
            actions = GameActions(onSuggestionSelected = { picked = it }),
        )

        composeRule.onNodeWithText("Spain").performClick()

        assertEquals(spain, picked)
    }

    @Test
    fun `the guess button waits for something to guess`() {
        setContent(playing(round()))

        composeRule.onNodeWithText("Guess").assertIsNotEnabled()
    }

    @Test
    fun `the guess button lights up once a name is typed`() {
        var submitted = 0
        setContent(
            playing(round()).copy(query = "Spain"),
            actions = GameActions(onSubmitGuess = { submitted++ }),
        )

        composeRule.onNodeWithText("Guess").assertIsEnabled().performClick()

        assertEquals(1, submitted)
    }

    @Test
    fun `giving up is reported`() {
        var gaveUp = 0
        setContent(playing(round()), actions = GameActions(onGiveUp = { gaveUp++ }))

        composeRule.onNodeWithText("Give up").performClick()

        assertEquals(1, gaveUp)
    }

    // --- Result --------------------------------------------------------------------------------

    @Test
    fun `solving reveals the answer, the score and every remaining clue`() {
        setContent(playing(round(cluesRevealed = 2, outcome = RoundOutcome.Solved(92))))

        composeRule.onNodeWithText("Correct!").assertIsDisplayed()
        composeRule.onNodeWithText("Portugal").assertIsDisplayed()
        composeRule.onNodeWithText("92 points").assertIsDisplayed()
        composeRule.onNodeWithText("Solved on 2 clues").assertIsDisplayed()
        // Withholding the clues once the answer is out would only be annoying.
        composeRule.onNodeWithText("The flag").assertIsDisplayed()
        // Nothing left to buy or to guess.
        composeRule.onNodeWithText("Another clue (−8)").assertDoesNotExist()
        composeRule.onNodeWithText("Give up").assertDoesNotExist()
    }

    @Test
    fun `running out of guesses says so`() {
        setContent(
            playing(
                round(
                    attempts = 5,
                    wrongGuesses = List(5) { "ES" },
                    outcome = RoundOutcome.Revealed(),
                ),
            ),
        )

        composeRule.onNodeWithText("Out of guesses.").assertIsDisplayed()
        composeRule.onNodeWithText("Portugal").assertIsDisplayed()
        composeRule.onNodeWithText("0 points").assertIsDisplayed()
    }

    @Test
    fun `giving up early says something different from running out`() {
        setContent(playing(round(outcome = RoundOutcome.Revealed())))

        composeRule.onNodeWithText("The answer was…").assertIsDisplayed()
    }

    @Test
    fun `a finished daily round points at tomorrow and offers practice`() {
        var practice = 0
        setContent(
            playing(round(outcome = RoundOutcome.Solved(60))),
            actions = GameActions(onPlayPractice = { practice++ }),
        )

        composeRule
            .onNodeWithText("That is today's challenge done. A new mystery country arrives tomorrow.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Practice round").performClick()

        assertEquals(1, practice)
    }

    @Test
    fun `a finished practice round offers a way back to the daily challenge`() {
        var daily = 0
        setContent(
            playing(round(mode = GameMode.PRACTICE, outcome = RoundOutcome.Solved(60))),
            actions = GameActions(onPlayDaily = { daily++ }),
        )

        composeRule.onNodeWithText("Play another").assertIsDisplayed()
        composeRule.onNodeWithText("Today's challenge").performClick()

        assertEquals(1, daily)
    }
}
