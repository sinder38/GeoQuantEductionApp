package com.example.geolearn.ui

import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.model.Difficulty
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.domain.model.ThemeMode
import com.example.geolearn.testing.FakeCountryRepository
import com.example.geolearn.testing.FakePreferencesRepository
import com.example.geolearn.testing.FakeStatsRepository
import com.example.geolearn.testing.country
import com.example.geolearn.ui.settings.SettingsViewModel
import com.example.geolearn.ui.settings.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val atlas = FakeCountryRepository(listOf(country("PT"), country("ES")))
    private val stats = FakeStatsRepository()
    private val preferences = FakePreferencesRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SettingsViewModel(atlas, stats, preferences)

    // --- Preferences --------------------------------------------------------------------------

    @Test
    fun `the defaults are on show before anything is changed`() = runTest {
        val state = viewModel().uiState.value.preferences

        assertEquals(Difficulty.STANDARD, state.difficulty)
        assertEquals(ThemeMode.SYSTEM, state.themeMode)
        assertEquals(MeasurementSystem.METRIC, state.measurementSystem)
        assertTrue(state.dynamicColor)
    }

    @Test
    fun `each choice is saved and read back through the state`() = runTest {
        val model = viewModel()

        model.setDifficulty(Difficulty.EXPERT)
        model.setThemeMode(ThemeMode.DARK)
        model.setMeasurementSystem(MeasurementSystem.IMPERIAL)
        model.setDynamicColor(false)

        val state = model.uiState.value.preferences
        assertEquals(Difficulty.EXPERT, state.difficulty)
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertEquals(MeasurementSystem.IMPERIAL, state.measurementSystem)
        assertFalse(state.dynamicColor)
    }

    @Test
    fun `a choice made elsewhere shows up here too`() = runTest {
        val model = viewModel()

        preferences.setThemeMode(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, model.uiState.value.preferences.themeMode)
    }

    // --- Syncing ------------------------------------------------------------------------------

    @Test
    fun `the cached country count is on the about section`() = runTest {
        assertEquals(2, viewModel().uiState.value.countryCount)
    }

    @Test
    fun `a successful refresh reports how many countries came back`() = runTest {
        atlas.syncResult = AppResult.Success(250)
        val model = viewModel()

        model.refreshCountries()

        assertEquals(SyncStatus.Succeeded(250), model.uiState.value.syncStatus)
        assertEquals(1, atlas.syncCount)
    }

    @Test
    fun `a failed refresh keeps the error for the screen to explain`() = runTest {
        atlas.syncResult = AppResult.Failure(AppError.Network())
        val model = viewModel()

        model.refreshCountries()

        assertEquals(SyncStatus.Failed(AppError.Network()), model.uiState.value.syncStatus)
    }

    // --- Reset --------------------------------------------------------------------------------

    @Test
    fun `reset clears the history and says so`() = runTest {
        val model = viewModel()

        model.resetProgress()

        assertEquals(1, stats.resetCount)
        assertTrue(model.uiState.value.progressWasReset)
    }

    @Test
    fun `reset leaves the player's settings alone`() = runTest {
        val model = viewModel()
        model.setDifficulty(Difficulty.EXPERT)

        model.resetProgress()

        assertEquals(Difficulty.EXPERT, model.uiState.value.preferences.difficulty)
    }
}
