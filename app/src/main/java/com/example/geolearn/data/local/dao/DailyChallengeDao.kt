package com.example.geolearn.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.geolearn.data.local.entity.DailyChallengeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyChallengeDao {

    @Query("SELECT * FROM daily_challenges WHERE epoch_day = :epochDay")
    fun observeForDay(epochDay: Long): Flow<DailyChallengeEntity?>

    @Query("SELECT * FROM daily_challenges WHERE epoch_day = :epochDay")
    suspend fun findForDay(epochDay: Long): DailyChallengeEntity?

    /** IGNORE not REPLACE: once a day's country is drawn it must stay drawn */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(challenge: DailyChallengeEntity): Long

    @Update
    suspend fun update(challenge: DailyChallengeEntity)

    @Query("SELECT * FROM daily_challenges ORDER BY epoch_day DESC LIMIT :limit")
    fun observeRecent(limit: Int = 30): Flow<List<DailyChallengeEntity>>

    /** Targets of the most recent days. fresh pick stops repeating itself */
    @Query("SELECT target_alpha2 FROM daily_challenges ORDER BY epoch_day DESC LIMIT :limit")
    suspend fun recentTargets(limit: Int): List<String>

    @Query("SELECT COUNT(*) FROM daily_challenges WHERE solved = 1")
    fun observeSolvedCount(): Flow<Int>

    @Query("DELETE FROM daily_challenges")
    suspend fun deleteAll()
}
