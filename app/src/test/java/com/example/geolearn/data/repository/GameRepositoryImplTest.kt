package com.example.geolearn.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.core.result.getOrNull
import com.example.geolearn.data.local.GeoLearnDatabase
import com.example.geolearn.data.local.entity.CapitalPayload
import com.example.geolearn.data.local.preferences.UserPreferencesDataSource
import com.example.geolearn.domain.game.Clue
import com.example.geolearn.domain.game.ClueKind
import com.example.geolearn.domain.game.Round
import com.example.geolearn.domain.game.RoundOutcome
import com.example.geolearn.domain.model.Difficulty
import com.example.geolearn.domain.model.GameMode
import com.example.geolearn.testing.FakeCountryRepository
import com.example.geolearn.testing.FakeTimeProvider
import com.example.geolearn.testing.FakeWeatherRepository
import com.example.geolearn.testing.country
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Rounds against a real Room database. The atlas and the weather service are faked because the
 * point here is what gets written down and what gets read back, not how a country was fetched.
 */
@RunWith(RobolectricTestRunner::class)
class GameRepositoryImplTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var database: GeoLearnDatabase
    private lateinit var preferences: UserPreferencesDataSource

    private val time = FakeTimeProvider(nowMillis = 1_700_000_000_000L, todayEpochDay = 20_673L)
    private val weather = FakeWeatherRepository()

    private val portugal = country(
        "PT",
        commonName = "Portugal",
        borders = listOf("ESX"),
        capitals = listOf(CapitalPayload("Lisbon", 38.72, -9.13)),
    )
    private val spain = country("ES", commonName = "Spain")
    private val taiwan = country("TW", commonName = "Taiwan", isUnMember = false)

    private val atlas = FakeCountryRepository(listOf(portugal, spain, taiwan))

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            GeoLearnDatabase::class.java,
        ).allowMainThreadQueries().build()

        preferences = UserPreferencesDataSource(
            PreferenceDataStoreFactory.create { temporaryFolder.newFile("game.preferences_pb") },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun repository() = GameRepositoryImpl(
        countryRepository = atlas,
        weatherRepository = weather,
        dailyChallengeDao = database.dailyChallengeDao(),
        guessDao = database.guessDao(),
        preferences = preferences,
        ioDispatcher = Dispatchers.Unconfined,
        timeProvider = time,
    )

    // --- Drawing the daily country ----------------------------------------------------------

    @Test
    fun `the first daily round of the day commits its country`() = runTest {
        val round = repository().dailyRound().getOrNull()

        assertNotNull(round)
        assertEquals(GameMode.DAILY, round!!.mode)
        assertEquals(time.todayEpochDay, round.epochDay)

        val stored = database.dailyChallengeDao().findForDay(time.todayEpochDay)
        assertEquals(round.target.alpha2, stored?.targetAlpha2)
    }

    @Test
    fun `asking again the same day gives the same country back`() = runTest {
        val repository = repository()
        val first = repository.dailyRound().getOrNull()
        val second = repository.dailyRound().getOrNull()

        assertEquals(first?.target?.alpha2, second?.target?.alpha2)
    }

    @Test
    fun `a country already committed for today is not re-rolled by a wider atlas`() = runTest {
        val repository = repository()
        val committed = requireNotNull(repository.dailyRound().getOrNull()).target.alpha2

        // A sync between two openings of the app changes what a fresh pick would land on. The
        // committed row is what keeps today's challenge from quietly becoming a different one.
        atlas.setCountries(
            listOf(portugal, spain, taiwan) + ('A'..'T').map { country("Z$it") },
        )

        assertEquals(committed, repository.dailyRound().getOrNull()?.target?.alpha2)
    }

    @Test
    fun `standard difficulty leaves non-members out of the pool`() = runTest {
        preferences.setDifficulty(Difficulty.STANDARD)
        atlas.setCountries(listOf(taiwan))

        assertEquals(AppResult.Failure(AppError.NoCachedData), repository().dailyRound())
    }

    @Test
    fun `expert difficulty lets non-members in`() = runTest {
        preferences.setDifficulty(Difficulty.EXPERT)
        atlas.setCountries(listOf(taiwan))

        assertEquals("TW", repository().dailyRound().getOrNull()?.target?.alpha2)
    }

    @Test
    fun `an empty atlas cannot produce a round`() = runTest {
        atlas.setCountries(emptyList())

        assertEquals(AppResult.Failure(AppError.NoCachedData), repository().dailyRound())
    }

    @Test
    fun `a committed country that fell out of the atlas reports no data rather than cheating`() =
        runTest {
            val repository = repository()
            repository.dailyRound()

            // The daily row is deliberately immutable, so if its country disappears there is no
            // honest round to serve.
            atlas.setCountries(emptyList())

            assertEquals(AppResult.Failure(AppError.NoCachedData), repository.dailyRound())
        }

    // --- Clues ------------------------------------------------------------------------------

    @Test
    fun `clues carry the live weather at the capital`() = runTest {
        atlas.setCountries(listOf(portugal))

        val round = requireNotNull(repository().dailyRound().getOrNull())

        assertEquals(1, weather.calls)
        assertNotNull((round.clues.first() as Clue.Weather).weather)
    }

    @Test
    fun `a weather outage costs the clue, not the round`() = runTest {
        atlas.setCountries(listOf(portugal))
        weather.failWith(AppError.Network())

        val round = requireNotNull(repository().dailyRound().getOrNull())

        assertEquals(ClueKind.entries.size, round.clues.size)
        assertNull((round.clues.first() as Clue.Weather).weather)
    }

    @Test
    fun `border codes are resolved to neighbour names`() = runTest {
        // Spain sits in the atlas but out of the playable pool, so Portugal is the only country
        // that can be drawn and its neighbour is still there to be looked up.
        atlas.setCountries(
            listOf(portugal, country("ES", commonName = "Spain", isUnMember = false)),
        )

        val round = requireNotNull(repository().dailyRound().getOrNull())
        val neighbours = round.clues.filterIsInstance<Clue.Neighbours>().single()

        assertEquals(listOf("Spain"), neighbours.names)
    }

    // --- Resuming -----------------------------------------------------------------------------

    @Test
    fun `an interrupted round comes back exactly as it was left`() = runTest {
        val repository = repository()
        val started = requireNotNull(repository.dailyRound().getOrNull())

        val played = started
            .revealNextClue()
            .revealNextClue()
            .withGuess(wrongAnswerFor(started))
        repository.saveProgress(played)

        val resumed = requireNotNull(repository.dailyRound().getOrNull())

        assertEquals(played.target.alpha2, resumed.target.alpha2)
        assertEquals(3, resumed.cluesRevealed)
        assertEquals(1, resumed.attempts)
        assertEquals(played.wrongGuesses, resumed.wrongGuesses)
        assertFalse(resumed.isOver)
    }

    @Test
    fun `a solved round comes back solved, with its score`() = runTest {
        val repository = repository()
        val started = requireNotNull(repository.dailyRound().getOrNull())
        val solved = started.revealNextClue().withGuess(started.target)
        repository.recordResult(solved)

        val resumed = requireNotNull(repository.dailyRound().getOrNull())

        assertTrue(resumed.isSolved)
        assertEquals(solved.outcome.score, resumed.outcome.score)
    }

    @Test
    fun `a round that was given up comes back finished and unsolved`() = runTest {
        val repository = repository()
        val started = requireNotNull(repository.dailyRound().getOrNull())
        repository.recordResult(started.givenUp())

        val resumed = requireNotNull(repository.dailyRound().getOrNull())

        assertTrue(resumed.isOver)
        assertFalse(resumed.isSolved)
        assertEquals(RoundOutcome.Revealed(0), resumed.outcome)
    }

    // --- Recording the result -------------------------------------------------------------

    @Test
    fun `a solved round is written into the play history`() = runTest {
        val repository = repository()
        val round = requireNotNull(repository.dailyRound().getOrNull())
        val solved = round.revealNextClue().withGuess(round.target)

        repository.recordResult(solved)

        val recorded = database.guessDao().observeRecent().first().single()
        assertEquals(round.target.alpha2, recorded.targetAlpha2)
        assertEquals(round.target.alpha2, recorded.guessedAlpha2)
        assertTrue(recorded.correct)
        assertEquals(round.target.region, recorded.region)
        assertEquals(GameMode.DAILY, recorded.mode)
        assertEquals(2, recorded.cluesRevealed)
        assertEquals(solved.outcome.score, recorded.score)
        assertEquals(time.nowMillis, recorded.playedAt)
    }

    @Test
    fun `giving up with nothing guessed records no guess at all`() = runTest {
        val repository = repository()
        val round = requireNotNull(repository.dailyRound().getOrNull())

        repository.recordResult(round.givenUp())

        val recorded = database.guessDao().observeRecent().first().single()
        assertNull(recorded.guessedAlpha2)
        assertFalse(recorded.correct)
        assertEquals(0, recorded.score)
    }

    @Test
    fun `running out of guesses records the last wrong one`() = runTest {
        val repository = repository()
        var round = requireNotNull(repository.dailyRound().getOrNull())
        val wrong = wrongAnswerFor(round)
        repeat(5) { round = round.withGuess(wrong) }

        repository.recordResult(round)

        assertEquals(wrong.alpha2, database.guessDao().observeRecent().first().single().guessedAlpha2)
    }

    @Test
    fun `finishing a daily round marks the day complete`() = runTest {
        val repository = repository()
        val round = requireNotNull(repository.dailyRound().getOrNull())

        repository.recordResult(round.withGuess(round.target))

        val stored = requireNotNull(database.dailyChallengeDao().findForDay(time.todayEpochDay))
        assertTrue(stored.completed)
        assertTrue(stored.solved)
    }

    @Test
    fun `a day that is already recorded cannot be recorded twice`() = runTest {
        val repository = repository()
        val round = requireNotNull(repository.dailyRound().getOrNull())
        val solved = round.withGuess(round.target)

        repository.recordResult(solved)
        repository.recordResult(solved)

        // Otherwise one day's play would inflate the accuracy figures on the stats screen.
        assertEquals(1, database.guessDao().observeRecent().first().size)
    }

    @Test
    fun `an unfinished round is not recorded`() = runTest {
        val repository = repository()
        val round = requireNotNull(repository.dailyRound().getOrNull())

        repository.recordResult(round)

        assertTrue(database.guessDao().observeRecent().first().isEmpty())
    }

    // --- Practice ---------------------------------------------------------------------------

    @Test
    fun `a practice round does not touch the daily challenge`() = runTest {
        val repository = repository()

        val round = requireNotNull(repository.practiceRound(exclude = emptySet()).getOrNull())
        repository.saveProgress(round.revealNextClue())

        assertEquals(GameMode.PRACTICE, round.mode)
        assertNull(database.dailyChallengeDao().findForDay(time.todayEpochDay))
    }

    @Test
    fun `practice skips the countries it has just served`() = runTest {
        atlas.setCountries(listOf(portugal, spain))

        val round = repository().practiceRound(exclude = setOf("PT")).getOrNull()

        assertEquals("ES", round?.target?.alpha2)
    }

    @Test
    fun `practice results land in the same history as daily ones`() = runTest {
        val repository = repository()
        val round = requireNotNull(repository.practiceRound(emptySet()).getOrNull())

        repository.recordResult(round.withGuess(round.target))

        val recorded = database.guessDao().observeRecent().first().single()
        assertEquals(GameMode.PRACTICE, recorded.mode)
        assertTrue(recorded.correct)
    }

    /** Any country that is not the answer */
    private fun wrongAnswerFor(round: Round) =
        listOf(portugal, spain, taiwan).first { it.alpha2 != round.target.alpha2 }
}
