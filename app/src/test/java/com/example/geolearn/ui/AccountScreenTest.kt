package com.example.geolearn.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.ui.account.AccountScreenContent
import com.example.geolearn.ui.account.AccountUiState
import com.example.geolearn.ui.account.ExploreStatus
import com.example.geolearn.ui.account.ExploredEntry
import com.example.geolearn.ui.account.ExploredRegion
import com.example.geolearn.ui.account.NAME_FIELD_TAG
import com.example.geolearn.ui.theme.GeoLearnTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The tall qualifier gives the lazy list room to compose the header and the map together */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1800dp")
class AccountScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val europe = ExploredRegion(
        region = "Europe",
        entries = listOf(
            ExploredEntry("PT", "Portugal", "🇵🇹", ExploreStatus.MASTERED),
            ExploredEntry("ES", "Spain", "🇪🇸", ExploreStatus.SEEN),
            ExploredEntry("FR", "France", "🇫🇷", ExploreStatus.UNSEEN),
        ),
    )

    private fun setContent(
        uiState: AccountUiState = AccountUiState(isLoading = false),
        onNameChange: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            GeoLearnTheme {
                AccountScreenContent(uiState = uiState, onNameChange = onNameChange)
            }
        }
    }

    private fun played() = AccountUiState(
        displayName = "Sinder",
        overall = OverallStats(total = 4, correct = 2, bestScore = 92, totalScore = 214),
        masteredCount = 1,
        regions = listOf(europe),
        isLoading = false,
    )

    // --- Profile ------------------------------------------------------------------------------

    @Test
    fun `a player with no name set is called Explorer`() {
        setContent()

        composeRule.onNodeWithText("Explorer").assertIsDisplayed()
    }

    @Test
    fun `a saved name replaces the placeholder`() {
        setContent(played())

        composeRule.onNodeWithText("Sinder").assertIsDisplayed()
    }

    private fun editName(name: String) {
        composeRule.onNodeWithContentDescription("Edit name").performClick()
        composeRule.onNodeWithTag(NAME_FIELD_TAG).performTextReplacement(name)
    }

    @Test
    fun `the name is not editable until asked for`() {
        setContent(played())

        composeRule.onNodeWithTag(NAME_FIELD_TAG).assertDoesNotExist()
    }

    @Test
    fun `a new name is reported once saved`() {
        var saved: String? = null
        setContent(played(), onNameChange = { saved = it })

        editName("Mapmaker")
        composeRule.onNodeWithContentDescription("Save").performClick()

        assertEquals("Mapmaker", saved)
    }

    @Test
    fun `saving closes the editor and shows the name back`() {
        setContent(played())

        editName("Mapmaker")
        composeRule.onNodeWithContentDescription("Save").performClick()

        composeRule.onNodeWithTag(NAME_FIELD_TAG).assertDoesNotExist()
    }

    @Test
    fun `the editor starts from the name already saved`() {
        setContent(played())

        composeRule.onNodeWithContentDescription("Edit name").performClick()

        composeRule.onNodeWithText("Sinder").assertIsDisplayed()
    }

    // --- Exploration summary ------------------------------------------------------------------

    @Test
    fun `the summary counts mastered countries against the whole atlas`() {
        setContent(played())

        composeRule.onNodeWithText("1 of 3 countries explored").assertIsDisplayed()
    }

    @Test
    fun `points earned are on show`() {
        setContent(played())

        composeRule.onNodeWithText("214 points earned").assertIsDisplayed()
    }

    // --- Explored map -------------------------------------------------------------------------

    @Test
    fun `every country in the region is on the map, explored or not`() {
        setContent(played())

        composeRule.onNodeWithText("Europe").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Portugal, Mastered").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Spain, Seen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("France, Not yet seen").assertIsDisplayed()
    }

    @Test
    fun `each region shows how much of it is mastered`() {
        setContent(played())

        composeRule.onNodeWithText("1 / 3").assertIsDisplayed()
    }

    @Test
    fun `a region with no name of its own is labelled Other`() {
        setContent(
            played().copy(
                regions = listOf(
                    ExploredRegion(
                        region = "",
                        entries = listOf(
                            ExploredEntry("AQ", "Antarctica", "🇦🇶", ExploreStatus.UNSEEN),
                        ),
                    ),
                ),
            ),
        )

        composeRule.onNodeWithText("Other").assertIsDisplayed()
    }

    @Test
    fun `an empty atlas invites a refresh instead of showing an empty map`() {
        setContent()

        composeRule.onNodeWithText("Refresh the country data and the world map will fill in here.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Explored map").assertDoesNotExist()
    }
}
