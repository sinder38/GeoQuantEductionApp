package com.example.geolearn.domain.repository

import com.example.geolearn.domain.model.Difficulty
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.domain.model.ThemeMode
import com.example.geolearn.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** What the player has chosen, and the only ways to change it */
interface PreferencesRepository {

    val preferences: Flow<UserPreferences>

    suspend fun setDisplayName(name: String)

    suspend fun setDifficulty(difficulty: Difficulty)

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun setMeasurementSystem(system: MeasurementSystem)

    suspend fun setLastCountrySyncAt(epochMillis: Long)

    suspend fun clear()

    /** For callers that need one value now rather than a flow to follow */
    suspend fun difficultyOnce(): Difficulty = preferences.first().difficulty

    suspend fun lastCountrySyncAtOnce(): Long = preferences.first().lastCountrySyncAt
}
