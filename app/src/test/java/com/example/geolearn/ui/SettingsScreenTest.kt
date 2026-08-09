package com.example.geolearn.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.geolearn.core.result.AppError
import com.example.geolearn.domain.model.Difficulty
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.domain.model.ThemeMode
import com.example.geolearn.domain.model.UserPreferences
import com.example.geolearn.ui.settings.SettingsActions
import com.example.geolearn.ui.settings.SettingsScreenContent
import com.example.geolearn.ui.settings.SettingsUiState
import com.example.geolearn.ui.settings.SyncStatus
import com.example.geolearn.ui.theme.GeoLearnTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The tall qualifier lets the whole scrolling settings list exist at once */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1800dp")
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        uiState: SettingsUiState = SettingsUiState(),
        actions: SettingsActions = SettingsActions(),
    ) {
        composeRule.setContent {
            GeoLearnTheme { SettingsScreenContent(uiState = uiState, actions = actions) }
        }
    }

    // --- Gameplay -----------------------------------------------------------------------------

    @Test
    fun `the saved difficulty is the one shown as picked`() {
        setContent(SettingsUiState(preferences = UserPreferences(difficulty = Difficulty.EXPERT)))

        composeRule.onNodeWithText("Expert").assertIsSelected()
    }

    @Test
    fun `picking a difficulty reports it`() {
        var picked: Difficulty? = null
        setContent(actions = SettingsActions(onDifficultyChange = { picked = it }))

        composeRule.onNodeWithText("Expert").performClick()

        assertEquals(Difficulty.EXPERT, picked)
    }

    @Test
    fun `picking a unit system reports it`() {
        var picked: MeasurementSystem? = null
        setContent(actions = SettingsActions(onMeasurementChange = { picked = it }))

        composeRule.onNodeWithText("Imperial").performClick()

        assertEquals(MeasurementSystem.IMPERIAL, picked)
    }

    // --- Appearance ---------------------------------------------------------------------------

    @Test
    fun `picking a theme reports it`() {
        var picked: ThemeMode? = null
        setContent(actions = SettingsActions(onThemeChange = { picked = it }))

        composeRule.onNodeWithText("Dark").performClick()

        assertEquals(ThemeMode.DARK, picked)
    }

    @Test
    fun `the wallpaper colour switch follows the saved value`() {
        setContent(SettingsUiState(preferences = UserPreferences(dynamicColor = false)))

        composeRule.onNodeWithText("Wallpaper colours").assertIsDisplayed()
        composeRule.onNode(isToggleable()).assertIsOff()
    }

    @Test
    fun `flipping the wallpaper colour switch reports it`() {
        var enabled: Boolean? = null
        setContent(actions = SettingsActions(onDynamicColorChange = { enabled = it }))

        composeRule.onNode(isToggleable()).assertIsOn().performClick()

        assertEquals(false, enabled)
    }

    // --- Data ---------------------------------------------------------------------------------

    @Test
    fun `a never synced atlas says so`() {
        setContent()

        composeRule.onNodeWithText("Never synced").assertIsDisplayed()
    }

    @Test
    fun `the refresh button is disabled while a refresh is running`() {
        setContent(SettingsUiState(syncStatus = SyncStatus.Running))

        composeRule.onNodeWithText("Refreshing…").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh country data").assertIsNotEnabled()
    }

    @Test
    fun `a refresh failure is explained in the player's words`() {
        setContent(SettingsUiState(syncStatus = SyncStatus.Failed(AppError.Network())))

        composeRule.onNodeWithText("No connection. Check your network and try again.")
            .assertIsDisplayed()
    }

    @Test
    fun `refreshing is reported`() {
        var refreshes = 0
        setContent(actions = SettingsActions(onRefreshCountries = { refreshes++ }))

        composeRule.onNodeWithText("Refresh country data").performClick()

        assertEquals(1, refreshes)
    }

    // --- Reset --------------------------------------------------------------------------------

    @Test
    fun `resetting asks first and does nothing until confirmed`() {
        var resets = 0
        setContent(actions = SettingsActions(onResetProgress = { resets++ }))

        composeRule.onNodeWithText("Reset progress").performClick()

        composeRule.onNodeWithText("Reset progress?").assertIsDisplayed()
        assertEquals(0, resets)
    }

    @Test
    fun `backing out of the confirmation leaves the history alone`() {
        var resets = 0
        setContent(actions = SettingsActions(onResetProgress = { resets++ }))
        composeRule.onNodeWithText("Reset progress").performClick()

        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithText("Reset progress?").assertDoesNotExist()
        assertEquals(0, resets)
    }

    @Test
    fun `confirming the reset goes through and closes the dialog`() {
        var resets = 0
        setContent(actions = SettingsActions(onResetProgress = { resets++ }))
        composeRule.onNodeWithText("Reset progress").performClick()

        composeRule.onNodeWithText("Reset").performClick()

        assertEquals(1, resets)
        composeRule.onNodeWithText("Reset progress?").assertDoesNotExist()
    }

    @Test
    fun `a finished reset is confirmed on screen`() {
        setContent(SettingsUiState(progressWasReset = true))

        composeRule.onNodeWithText("Progress cleared.").assertIsDisplayed()
    }

    // --- About --------------------------------------------------------------------------------

    @Test
    fun `the about section counts what is cached`() {
        setContent(SettingsUiState(countryCount = 245))

        composeRule.onNodeWithText("245 countries cached").assertIsDisplayed()
    }
}
