package com.example.geolearn.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.geolearn.data.local.dao.CountryDao
import com.example.geolearn.data.local.dao.GuessDao
import com.example.geolearn.testing.countryEntity
import com.example.geolearn.testing.guessEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.TimeUnit

/**
 * The statistics screen is built entirely from aggregate queries over the guess history, so
 * these tests are what stand between the app and quietly wrong accuracy figures.
 */
@RunWith(RobolectricTestRunner::class)
class GuessDaoTest {

    private lateinit var database: GeoLearnDatabase
    private lateinit var guessDao: GuessDao
    private lateinit var countryDao: CountryDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            GeoLearnDatabase::class.java,
        ).allowMainThreadQueries().build()
        guessDao = database.guessDao()
        countryDao = database.countryDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `overall stats count totals, correct answers and the best single score`() = runTest {
        guessDao.insert(guessEntity("DE", correct = true, score = 100))
        guessDao.insert(guessEntity("FR", correct = true, score = 60))
        guessDao.insert(guessEntity("JP", correct = false, score = 0))

        val stats = guessDao.observeOverallStats().first()

        assertEquals(3, stats.total)
        assertEquals(2, stats.correct)
        assertEquals(100, stats.bestScore)
        assertEquals(160, stats.totalScore)
        assertEquals(2f / 3f, stats.accuracy, 0.001f)
    }

    @Test
    fun `overall stats on an empty history report zero rather than dividing by zero`() =
        runTest {
            val stats = guessDao.observeOverallStats().first()

            assertEquals(0, stats.total)
            assertEquals(0f, stats.accuracy, 0.001f)
        }

    @Test
    fun `region accuracy groups by region`() = runTest {
        guessDao.insert(guessEntity("DE", correct = true, region = "Europe"))
        guessDao.insert(guessEntity("FR", correct = true, region = "Europe"))
        guessDao.insert(guessEntity("IT", correct = false, region = "Europe"))
        guessDao.insert(guessEntity("KE", correct = false, region = "Africa"))

        val byRegion = guessDao.observeRegionAccuracy().first().associateBy { it.region }

        assertEquals(3, byRegion.getValue("Europe").total)
        assertEquals(2, byRegion.getValue("Europe").correct)
        assertEquals(2f / 3f, byRegion.getValue("Europe").accuracy, 0.001f)
        assertEquals(0f, byRegion.getValue("Africa").accuracy, 0.001f)
    }

    @Test
    fun `explored countries join back to the cache for names and flags`() = runTest {
        countryDao.upsertAll(
            listOf(
                countryEntity("DE", commonName = "Germany", flagEmoji = "🇩🇪"),
                countryEntity("JP", commonName = "Japan", flagEmoji = "🇯🇵", region = "Asia"),
            ),
        )
        guessDao.insert(guessEntity("DE", correct = false, playedAt = 1_000))
        guessDao.insert(guessEntity("DE", correct = true, playedAt = 2_000))
        guessDao.insert(guessEntity("JP", correct = false, playedAt = 3_000))

        val explored = guessDao.observeExploredCountries().first().associateBy { it.alpha2 }

        assertEquals(2, explored.size)
        assertEquals("Germany", explored.getValue("DE").commonName)
        assertEquals("🇩🇪", explored.getValue("DE").flagEmoji)
        assertEquals(2, explored.getValue("DE").timesSeen)
        assertEquals(1, explored.getValue("DE").timesCorrect)
        assertEquals(2_000L, explored.getValue("DE").lastPlayedAt)
        assertTrue(explored.getValue("DE").isMastered)
        // Seen but never solved, so it shows on the map as visited rather than mastered.
        assertFalse(explored.getValue("JP").isMastered)
    }

    @Test
    fun `a country guessed before it fell out of the cache is left off the map`() = runTest {
        // No matching row in `countries`, so the inner join drops it - there is nothing to draw.
        guessDao.insert(guessEntity("XX", correct = true))

        assertTrue(guessDao.observeExploredCountries().first().isEmpty())
    }

    @Test
    fun `mastered count counts each country once however often it was played`() = runTest {
        guessDao.insert(guessEntity("DE", correct = true))
        guessDao.insert(guessEntity("DE", correct = true))
        guessDao.insert(guessEntity("FR", correct = true))
        guessDao.insert(guessEntity("JP", correct = false))

        assertEquals(2, guessDao.observeMasteredCount().first())
    }

    @Test
    fun `played days bucket timestamps by local day, not UTC day`() = runTest {
        // 22:00 UTC on 1970-01-01 is already 1970-01-02 for a player three hours ahead.
        val lateEvening = TimeUnit.HOURS.toMillis(22)
        guessDao.insert(guessEntity("DE", correct = true, playedAt = lateEvening))

        val utcDays = guessDao.observePlayedDays(utcOffsetMillis = 0).first()
        val aheadDays =
            guessDao.observePlayedDays(utcOffsetMillis = TimeUnit.HOURS.toMillis(3)).first()

        assertEquals(0L, utcDays.single().epochDay)
        assertEquals(1L, aheadDays.single().epochDay)
    }

    @Test
    fun `played days collapse several rounds on one day into a single entry`() = runTest {
        guessDao.insert(guessEntity("DE", correct = true, playedAt = TimeUnit.HOURS.toMillis(1)))
        guessDao.insert(guessEntity("FR", correct = true, playedAt = TimeUnit.HOURS.toMillis(5)))
        guessDao.insert(guessEntity("JP", correct = false, playedAt = TimeUnit.HOURS.toMillis(9)))
        guessDao.insert(guessEntity("KE", correct = true, playedAt = TimeUnit.HOURS.toMillis(30)))

        val days = guessDao.observePlayedDays(utcOffsetMillis = 0).first()

        assertEquals(2, days.size)
        // Newest first.
        assertEquals(1L, days[0].epochDay)
        assertEquals(0L, days[1].epochDay)
        assertEquals(2, days[1].solved)
    }

    @Test
    fun `history survives a rebuild of the country cache`() = runTest {
        countryDao.upsertAll(listOf(countryEntity("DE", commonName = "Germany")))
        guessDao.insert(guessEntity("DE", correct = true))

        // A sync wipes and refills `countries`; the guess history must not go with it.
        countryDao.replaceAll(listOf(countryEntity("DE", commonName = "Germany")))

        assertEquals(1, guessDao.observeOverallStats().first().total)
        assertEquals(1, guessDao.observeExploredCountries().first().size)
    }
}
