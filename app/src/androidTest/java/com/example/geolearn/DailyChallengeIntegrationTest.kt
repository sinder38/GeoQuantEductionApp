package com.example.geolearn

import com.example.geolearn.core.result.AppResult
import com.example.geolearn.data.local.dao.DailyChallengeDao
import com.example.geolearn.data.local.dao.GuessDao
import com.example.geolearn.domain.game.Clue
import com.example.geolearn.domain.game.ClueKind
import com.example.geolearn.domain.game.Round
import com.example.geolearn.domain.game.Scoring
import com.example.geolearn.domain.model.GameMode
import com.example.geolearn.domain.repository.CountryRepository
import com.example.geolearn.domain.repository.GameRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

/**
 * A whole round played through the real Hilt graph on a device, against live REST Countries and
 * Open-Meteo data.
 *
 * The JVM tests fake the atlas and the weather service, so this is the only place that proves a
 * real country actually carries enough data to produce a playable set of clues, and that a
 * finished round lands in the history the statistics screen reads.
 */
@HiltAndroidTest
class DailyChallengeIntegrationTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    lateinit var countryRepository: CountryRepository

    @Inject
    lateinit var dailyChallengeDao: DailyChallengeDao

    @Inject
    lateinit var guessDao: GuessDao

    @Before
    fun setUp() {
        hiltRule.inject()
        // The in-memory database starts empty, so every test here pays for one sync.
        runBlocking { countryRepository.sync(force = true) }
    }

    @Test
    fun aDailyRoundIsDealtFromLiveData() = runBlocking {
        val round = requireNotNull(gameRepository.dailyRound().success())

        assertEquals(GameMode.DAILY, round.mode)
        assertEquals(ClueKind.entries.size, round.clues.size)
        assertEquals(1, round.cluesRevealed)
        assertEquals(Scoring.BASE_SCORE, round.scoreOnNextGuess)

        // Whatever country came up must be one a player could reasonably be asked about.
        assertTrue(round.target.flagPngUrl.isNotBlank())
        assertNotNull(round.target.primaryCapital)
        assertTrue(round.target.population > 0)
    }

    @Test
    fun theOpeningClueCarriesLiveWeatherFromTheCapital() = runBlocking {
        val round = requireNotNull(gameRepository.dailyRound().success())

        val weather = (round.clues.first() as Clue.Weather).weather
        assertNotNull("No live weather for ${round.target.primaryCapital?.name}", weather)
        assertTrue("Implausible temperature", weather!!.temperatureC in -70.0..60.0)
        assertTrue(weather.timezone.isNotBlank())
    }

    @Test
    fun theSameCountryIsServedForTheRestOfTheDay() = runBlocking {
        val first = requireNotNull(gameRepository.dailyRound().success())
        val second = requireNotNull(gameRepository.dailyRound().success())

        assertEquals(first.target.alpha2, second.target.alpha2)
        assertEquals(1, dailyChallengeDao.observeRecent().first().size)
    }

    @Test
    fun anInterruptedRoundIsResumedFromDisk() = runBlocking {
        val started = requireNotNull(gameRepository.dailyRound().success())
        val wrong = countryRepository.playableCountries(unMembersOnly = false)
            .first { it.alpha2 != started.target.alpha2 }

        gameRepository.saveProgress(started.revealNextClue().withGuess(wrong))

        val resumed = requireNotNull(gameRepository.dailyRound().success())
        assertEquals(2, resumed.cluesRevealed)
        assertEquals(listOf(wrong.alpha2), resumed.wrongGuesses)
        assertFalse(resumed.isOver)
    }

    @Test
    fun solvingARoundWritesItIntoThePlayHistory() = runBlocking {
        val round = requireNotNull(gameRepository.dailyRound().success())

        gameRepository.recordResult(round.withGuess(round.target))

        val recorded = guessDao.observeRecent().first().single()
        assertEquals(round.target.alpha2, recorded.targetAlpha2)
        assertTrue(recorded.correct)
        assertEquals(Scoring.BASE_SCORE, recorded.score)

        // ...and the statistics queries pick it straight up.
        assertEquals(1, guessDao.observeOverallStats().first().total)
        assertEquals(1, guessDao.observeMasteredCount().first())
        assertEquals(round.target.commonName, guessDao.observeExploredCountries().first().single().commonName)
    }

    @Test
    fun aPracticeRoundLeavesTheDailyChallengeAlone() = runBlocking {
        val practice = requireNotNull(gameRepository.practiceRound(emptySet()).success())
        gameRepository.recordResult(practice.givenUp())

        assertEquals(GameMode.PRACTICE, practice.mode)
        assertTrue(dailyChallengeDao.observeRecent().first().isEmpty())
        assertEquals(GameMode.PRACTICE, guessDao.observeRecent().first().single().mode)
    }

    private fun AppResult<Round>.success(): Round = when (this) {
        is AppResult.Success -> data
        is AppResult.Failure -> error("Could not deal a round: $error")
    }
}
