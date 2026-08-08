package com.example.geolearn.data.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.geolearn.domain.model.Difficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    /** Epoch millis of the last successful country sync. 0 if never synced */
    val lastCountrySyncAt: Flow<Long> = dataStore.data
        .catch { cause -> if (cause is IOException) emit(emptyPreferences()) else throw cause }
        .map { it[Keys.LAST_COUNTRY_SYNC_AT] ?: 0L }

    suspend fun lastCountrySyncAtOnce(): Long = lastCountrySyncAt.first()

    suspend fun setLastCountrySyncAt(epochMillis: Long) {
        dataStore.edit { it[Keys.LAST_COUNTRY_SYNC_AT] = epochMillis }
    }

    val difficulty: Flow<Difficulty> = dataStore.data
        .catch { cause -> if (cause is IOException) emit(emptyPreferences()) else throw cause }
        .map { preferences ->
            preferences[Keys.DIFFICULTY]
                ?.let { name -> runCatching { Difficulty.valueOf(name) }.getOrNull() }
                ?: Difficulty.STANDARD
        }

    suspend fun difficultyOnce(): Difficulty = difficulty.first()

    suspend fun setDifficulty(difficulty: Difficulty) {
        dataStore.edit { it[Keys.DIFFICULTY] = difficulty.name }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private fun emptyPreferences(): Preferences =
        androidx.datastore.preferences.core.emptyPreferences()

    private object Keys {
        val LAST_COUNTRY_SYNC_AT = longPreferencesKey("last_country_sync_at")
        val DIFFICULTY = stringPreferencesKey("difficulty")
    }
}
