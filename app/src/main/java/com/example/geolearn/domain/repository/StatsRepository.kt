package com.example.geolearn.domain.repository

import com.example.geolearn.data.local.projection.ExploredCountry
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.data.local.projection.RegionAccuracy
import kotlinx.coroutines.flow.Flow

/** Progress derived from the recorded guess history */
interface StatsRepository {

    fun observeOverallStats(): Flow<OverallStats>

    fun observeRegionAccuracy(): Flow<List<RegionAccuracy>>

    fun observeExploredCountries(): Flow<List<ExploredCountry>>

    fun observeMasteredCount(): Flow<Int>

    /** Length of the current run of consecutive days with at least one round played */
    suspend fun currentStreak(): Int

    /** The longest such run the player has ever managed */
    suspend fun longestStreak(): Int

    /** Wipes play history. Country reference data is left alone */
    suspend fun resetProgress()
}
