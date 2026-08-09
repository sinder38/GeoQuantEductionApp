package com.example.geolearn.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.geolearn.data.local.entity.GuessEntity
import com.example.geolearn.data.local.projection.ExploredCountry
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.data.local.projection.PlayedDay
import com.example.geolearn.data.local.projection.RegionAccuracy
import kotlinx.coroutines.flow.Flow

@Dao
interface GuessDao {

    @Insert
    suspend fun insert(guess: GuessEntity): Long

    @Query("SELECT * FROM guesses ORDER BY played_at DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<GuessEntity>>

    @Query(
        """
        SELECT COUNT(*) AS total,
               COALESCE(SUM(correct), 0) AS correct,
               COALESCE(MAX(score), 0) AS best_score,
               COALESCE(SUM(score), 0) AS total_score
        FROM guesses
        """,
    )
    fun observeOverallStats(): Flow<OverallStats>

    @Query(
        """
        SELECT region,
               COUNT(*) AS total,
               COALESCE(SUM(correct), 0) AS correct
        FROM guesses
        WHERE region != ''
        GROUP BY region
        ORDER BY total DESC, region ASC
        """,
    )
    fun observeRegionAccuracy(): Flow<List<RegionAccuracy>>

    /** Every country the player has met, joined back to the cached country for its name and flag */
    @Query(
        """
        SELECT c.alpha2 AS alpha2,
               c.common_name AS common_name,
               c.region AS region,
               c.flag_emoji AS flag_emoji,
               COUNT(g.id) AS times_seen,
               COALESCE(SUM(g.correct), 0) AS times_correct,
               MAX(g.played_at) AS last_played_at
        FROM guesses g
        INNER JOIN countries c ON c.alpha2 = g.target_alpha2
        GROUP BY c.alpha2, c.common_name, c.region, c.flag_emoji
        ORDER BY c.common_name COLLATE NOCASE ASC
        """,
    )
    fun observeExploredCountries(): Flow<List<ExploredCountry>>

    /** Distinct local days with at least one round, newest first */
    @Query(
        """
        SELECT ((played_at + :utcOffsetMillis) / 86400000) AS epoch_day,
               COALESCE(SUM(correct), 0) AS solved
        FROM guesses
        GROUP BY epoch_day
        ORDER BY epoch_day DESC
        """,
    )
    fun observePlayedDays(utcOffsetMillis: Long): Flow<List<PlayedDay>>

    @Query("SELECT COUNT(DISTINCT target_alpha2) FROM guesses WHERE correct = 1")
    fun observeMasteredCount(): Flow<Int>

    @Query("DELETE FROM guesses")
    suspend fun deleteAll()
}
