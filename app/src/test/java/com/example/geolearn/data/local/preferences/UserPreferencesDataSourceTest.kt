package com.example.geolearn.data.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.geolearn.domain.model.Difficulty
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.domain.model.ThemeMode
import com.example.geolearn.domain.model.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserPreferencesDataSourceTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var store: DataStore<Preferences>
    private lateinit var source: UserPreferencesDataSource

    /** Its own scope, so the store's coroutines stop before the temporary folder is swept */
    private val storeScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Before
    fun setUp() {
        store = PreferenceDataStoreFactory.create(scope = storeScope) {
            temporaryFolder.newFile("test.preferences_pb")
        }
        source = UserPreferencesDataSource(store)
    }

    @After
    fun tearDown() {
        storeScope.cancel()
    }

    private suspend fun current(): UserPreferences = source.preferences.first()

    @Test
    fun `an untouched store reports the defaults`() = runTest {
        assertEquals(UserPreferences(), current())
    }

    @Test
    fun `every choice survives a write and a read`() = runTest {
        source.setDisplayName("Sinder")
        source.setDifficulty(Difficulty.EXPERT)
        source.setThemeMode(ThemeMode.DARK)
        source.setDynamicColor(false)
        source.setMeasurementSystem(MeasurementSystem.IMPERIAL)
        source.setLastCountrySyncAt(1_770_000_000_000L)

        assertEquals(
            UserPreferences(
                displayName = "Sinder",
                difficulty = Difficulty.EXPERT,
                themeMode = ThemeMode.DARK,
                dynamicColor = false,
                measurementSystem = MeasurementSystem.IMPERIAL,
                lastCountrySyncAt = 1_770_000_000_000L,
            ),
            current(),
        )
    }

    @Test
    fun `a name of spaces is stored as no name at all`() = runTest {
        source.setDisplayName("   ")

        assertEquals("", current().displayName)
    }

    @Test
    fun `surrounding spaces are trimmed off a real name`() = runTest {
        source.setDisplayName("  Sinder  ")

        assertEquals("Sinder", current().displayName)
    }

    @Test
    fun `a stored enum name that no longer exists falls back to the default`() = runTest {
        // A renamed or removed constant must not crash the app on the next launch.
        store.edit { it[stringPreferencesKey("difficulty")] = "IMPOSSIBLE" }

        assertEquals(Difficulty.STANDARD, current().difficulty)
    }

    @Test
    fun `the individual reads agree with the snapshot`() = runTest {
        source.setDifficulty(Difficulty.EXPERT)
        source.setLastCountrySyncAt(42L)

        assertEquals(Difficulty.EXPERT, source.difficultyOnce())
        assertEquals(42L, source.lastCountrySyncAtOnce())
    }

    @Test
    fun `clear puts everything back to the defaults`() = runTest {
        source.setDisplayName("Sinder")
        source.setThemeMode(ThemeMode.LIGHT)

        source.clear()

        assertEquals(UserPreferences(), current())
    }

    @Test
    fun `a later write replaces the earlier one`() = runTest {
        source.setThemeMode(ThemeMode.DARK)
        source.setThemeMode(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, current().themeMode)
    }
}
