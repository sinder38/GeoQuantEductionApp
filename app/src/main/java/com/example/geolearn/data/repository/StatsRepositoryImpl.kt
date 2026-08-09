package com.example.geolearn.data.repository

import com.example.geolearn.core.di.IoDispatcher
import com.example.geolearn.core.time.TimeProvider
import com.example.geolearn.data.local.dao.DailyChallengeDao
import com.example.geolearn.data.local.dao.GuessDao
import com.example.geolearn.data.local.projection.ExploredCountry
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.data.local.projection.RegionAccuracy
import com.example.geolearn.domain.model.Streaks
import com.example.geolearn.domain.repository.StatsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StatsRepositoryImpl @Inject constructor(
    private val guessDao: GuessDao,
    private val dailyChallengeDao: DailyChallengeDao,
    private val timeProvider: TimeProvider,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : StatsRepository {

    override fun observeOverallStats(): Flow<OverallStats> = guessDao.observeOverallStats()

    override fun observeRegionAccuracy(): Flow<List<RegionAccuracy>> =
        guessDao.observeRegionAccuracy()

    override fun observeExploredCountries(): Flow<List<ExploredCountry>> =
        guessDao.observeExploredCountries()

    override fun observeMasteredCount(): Flow<Int> = guessDao.observeMasteredCount()

    /** The UTC offset is read once per subscription, not per emission */
    override fun observeStreaks(): Flow<Streaks> =
        guessDao.observePlayedDays(timeProvider.utcOffsetMillis()).map { played ->
            val days = played.map { it.epochDay }
            Streaks(
                current = currentStreakOf(days, timeProvider.todayEpochDay()),
                longest = longestStreakOf(days),
            )
        }

    override suspend fun resetProgress() = withContext(ioDispatcher) {
        guessDao.deleteAll()
        dailyChallengeDao.deleteAll()
    }

    companion object {
        /** Counts back from today over all played days */
        fun currentStreakOf(playedDays: List<Long>, today: Long): Int {
            val days = playedDays.toSortedSet().reversed()
            val mostRecent = days.firstOrNull() ?: return 0
            if (mostRecent < today - 1) return 0

            var streak = 0
            var expected = mostRecent
            for (day in days) {
                if (day != expected) break
                streak++
                expected--
            }
            return streak
        }

        /** The longest run of consecutive days anywhere in the history */
        fun longestStreakOf(playedDays: List<Long>): Int {
            val days = playedDays.toSortedSet().toList()
            if (days.isEmpty()) return 0

            var longest = 1
            var run = 1
            for (i in 1 until days.size) {
                run = if (days[i] == days[i - 1] + 1) run + 1 else 1
                longest = maxOf(longest, run)
            }
            return longest
        }
    }
}
