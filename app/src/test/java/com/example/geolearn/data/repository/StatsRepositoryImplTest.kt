package com.example.geolearn.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.geolearn.data.local.GeoLearnDatabase
import com.example.geolearn.data.local.entity.DailyChallengeEntity
import com.example.geolearn.testing.FakeTimeProvider
import com.example.geolearn.testing.countryEntity
import com.example.geolearn.testing.guessEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.TimeUnit

/**
 * The streak numbers over a real database. The counting rules themselves live in
 * StreakCalculationTest; what matters here is that the right days reach them.
 */
@RunWith(RobolectricTestRunner::class)
class StatsRepositoryImplTest {

    private lateinit var database: GeoLearnDatabase
    private val time = FakeTimeProvider(todayEpochDay = 10L)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            GeoLearnDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun repository() = StatsRepositoryImpl(
        guessDao = database.guessDao(),
        dailyChallengeDao = database.dailyChallengeDao(),
        timeProvider = time,
        ioDispatcher = Dispatchers.Unconfined,
    )

    /** Guesses are stored as timestamps, so a day number has to be turned back into one */
    private fun onDay(epochDay: Long): Long = TimeUnit.DAYS.toMillis(epochDay)

    @Test
    fun `no history means no streak`() = runTest {
        assertEquals(0, repository().observeStreaks().first().current)
    }

    @Test
    fun `three days in a row counts as three`() = runTest {
        database.guessDao().insert(guessEntity("DE", correct = true, playedAt = onDay(8)))
        database.guessDao().insert(guessEntity("FR", correct = true, playedAt = onDay(9)))
        database.guessDao().insert(guessEntity("JP", correct = true, playedAt = onDay(10)))

        val streaks = repository().observeStreaks().first()

        assertEquals(3, streaks.current)
        assertEquals(3, streaks.longest)
    }

    @Test
    fun `a losing round still keeps the streak alive`() = runTest {
        // Turning up counts; the streak is about showing up, not about winning.
        database.guessDao().insert(guessEntity("DE", correct = false, playedAt = onDay(9)))
        database.guessDao().insert(guessEntity("FR", correct = false, playedAt = onDay(10)))

        assertEquals(2, repository().observeStreaks().first().current)
    }

    @Test
    fun `a gap of one day breaks the current streak but not the record`() = runTest {
        database.guessDao().insert(guessEntity("DE", correct = true, playedAt = onDay(5)))
        database.guessDao().insert(guessEntity("FR", correct = true, playedAt = onDay(6)))
        database.guessDao().insert(guessEntity("JP", correct = true, playedAt = onDay(7)))
        // Nothing on day 8, then back today.
        database.guessDao().insert(guessEntity("KE", correct = true, playedAt = onDay(10)))

        val streaks = repository().observeStreaks().first()

        assertEquals(1, streaks.current)
        assertEquals(3, streaks.longest)
    }

    @Test
    fun `yesterday still counts as a live streak, since today is not over`() = runTest {
        database.guessDao().insert(guessEntity("DE", correct = true, playedAt = onDay(9)))

        assertEquals(1, repository().observeStreaks().first().current)
    }

    @Test
    fun `a round played today extends yesterday's streak`() = runTest {
        val repository = repository()
        database.guessDao().insert(guessEntity("DE", correct = true, playedAt = onDay(9)))
        assertEquals(1, repository.observeStreaks().first().current)

        database.guessDao().insert(guessEntity("FR", correct = true, playedAt = onDay(10)))

        assertEquals(2, repository.observeStreaks().first().current)
    }

    @Test
    fun `the player's timezone decides which day a round belongs to`() = runTest {
        // 23:00 UTC on day 9 is already day 10 for someone two hours ahead.
        database.guessDao().insert(
            guessEntity("DE", correct = true, playedAt = onDay(9) + TimeUnit.HOURS.toMillis(23)),
        )

        time.utcOffsetMillis = TimeUnit.HOURS.toMillis(2)

        assertEquals(1, repository().observeStreaks().first().current)
    }

    // --- Reset ---------------------------------------------------------------------------------

    @Test
    fun `reset clears the history and the daily challenge, but keeps the atlas`() = runTest {
        database.countryDao().upsertAll(listOf(countryEntity("DE", commonName = "Germany")))
        database.guessDao().insert(guessEntity("DE", correct = true))
        database.dailyChallengeDao().insertIfAbsent(
            DailyChallengeEntity(epochDay = 10L, targetAlpha2 = "DE"),
        )

        repository().resetProgress()

        assertEquals(0, database.guessDao().observeOverallStats().first().total)
        assertNull(database.dailyChallengeDao().findForDay(10L))
        assertEquals(1, database.countryDao().count())
    }

    @Test
    fun `reset leaves the explored map empty`() = runTest {
        database.countryDao().upsertAll(listOf(countryEntity("DE", commonName = "Germany")))
        database.guessDao().insert(guessEntity("DE", correct = true))

        repository().resetProgress()

        assertTrue(database.guessDao().observeExploredCountries().first().isEmpty())
        assertEquals(0, repository().observeStreaks().first().longest)
    }
}
