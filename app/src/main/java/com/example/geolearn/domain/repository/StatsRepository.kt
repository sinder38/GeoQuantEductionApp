package com.example.geolearn.domain.repository

import com.example.geolearn.data.local.projection.ExploredCountry
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.data.local.projection.RegionAccuracy
import com.example.geolearn.domain.model.Streaks
import kotlinx.coroutines.flow.Flow

/** Progress derived from the recorded guess history */
interface StatsRepository {

    fun observeOverallStats(): Flow<OverallStats>

    fun observeRegionAccuracy(): Flow<List<RegionAccuracy>>

    fun observeExploredCountries(): Flow<List<ExploredCountry>>

    fun observeMasteredCount(): Flow<Int>

    /** Runs of consecutive days with at least one round played */
    fun observeStreaks(): Flow<Streaks>

    /** Wipes play history. Country reference data is left alone */
    suspend fun resetProgress()
}
