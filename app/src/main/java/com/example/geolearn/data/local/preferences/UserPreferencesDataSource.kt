package com.example.geolearn.data.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.geolearn.domain.model.Difficulty
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.domain.model.ThemeMode
import com.example.geolearn.domain.model.UserPreferences
import com.example.geolearn.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : PreferencesRepository {

    override val preferences: Flow<UserPreferences> = dataStore.data
        .catch { cause -> if (cause is IOException) emit(emptyPreferences()) else throw cause }
        .map { stored ->
            UserPreferences(
                displayName = stored[Keys.DISPLAY_NAME].orEmpty(),
                difficulty = stored.enum(Keys.DIFFICULTY, Difficulty.entries, Difficulty.STANDARD),
                themeMode = stored.enum(Keys.THEME_MODE, ThemeMode.entries, ThemeMode.SYSTEM),
                dynamicColor = stored[Keys.DYNAMIC_COLOR] ?: true,
                measurementSystem = stored.enum(
                    Keys.MEASUREMENT,
                    MeasurementSystem.entries,
                    MeasurementSystem.METRIC,
                ),
                lastCountrySyncAt = stored[Keys.LAST_COUNTRY_SYNC_AT] ?: 0L,
            )
        }

    override suspend fun setLastCountrySyncAt(epochMillis: Long) {
        dataStore.edit { it[Keys.LAST_COUNTRY_SYNC_AT] = epochMillis }
    }

    /** Trimmed, because a name of spaces would show as blank but not read as blank */
    override suspend fun setDisplayName(name: String) {
        dataStore.edit { it[Keys.DISPLAY_NAME] = name.trim() }
    }

    override suspend fun setDifficulty(difficulty: Difficulty) {
        dataStore.edit { it[Keys.DIFFICULTY] = difficulty.name }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setMeasurementSystem(system: MeasurementSystem) {
        dataStore.edit { it[Keys.MEASUREMENT] = system.name }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    /** Enums are stored by name, so reordering them cannot change a saved choice */
    private fun <T : Enum<T>> Preferences.enum(
        key: Preferences.Key<String>,
        options: List<T>,
        fallback: T,
    ): T = this[key]?.let { name -> options.firstOrNull { it.name == name } } ?: fallback

    private object Keys {
        val LAST_COUNTRY_SYNC_AT = longPreferencesKey("last_country_sync_at")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val MEASUREMENT = stringPreferencesKey("measurement_system")
    }
}
