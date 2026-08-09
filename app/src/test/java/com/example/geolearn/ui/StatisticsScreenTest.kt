package com.example.geolearn.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.data.local.projection.RegionAccuracy
import com.example.geolearn.domain.model.Streaks
import com.example.geolearn.ui.statistics.StatisticsScreenContent
import com.example.geolearn.ui.statistics.StatisticsUiState
import com.example.geolearn.ui.theme.GeoLearnTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The tall qualifier gives the lazy list room to compose every tile and region row */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1800dp")
class StatisticsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(state: StatisticsUiState) {
        composeRule.setContent {
            GeoLearnTheme { StatisticsScreenContent(uiState = state) }
        }
    }

    @Test
    fun invitesTheFirstRoundWhenThereIsNoHistory() {
        setContent(StatisticsUiState(isLoading = false))

        composeRule.onNodeWithText("Play a round and your progress will show up here.")
            .assertIsDisplayed()
    }

    @Test
    fun showsHeadlineFiguresOnceRoundsHaveBeenPlayed() {
        setContent(
            StatisticsUiState(
                overall = OverallStats(total = 24, correct = 18, bestScore = 100, totalScore = 1420),
                masteredCount = 15,
                isLoading = false,
            ),
        )

        composeRule.onNodeWithText("24").assertIsDisplayed()
        // 18/24 rounds to 75%.
        composeRule.onNodeWithText("75%").assertIsDisplayed()
        composeRule.onNodeWithText("15").assertIsDisplayed()
        composeRule.onNodeWithText("100").assertIsDisplayed()
    }

    @Test
    fun roundsAccuracyToTheNearestWholePercent() {
        setContent(
            StatisticsUiState(
                overall = OverallStats(total = 3, correct = 2),
                isLoading = false,
            ),
        )

        // 2/3 is 66.67%, which should read as 67% rather than 66%.
        composeRule.onNodeWithText("67%").assertIsDisplayed()
    }

    @Test
    fun readsEachRegionRowAsOneSentenceForScreenReaders() {
        setContent(
            StatisticsUiState(
                overall = OverallStats(total = 10, correct = 9),
                byRegion = listOf(RegionAccuracy("Europe", total = 10, correct = 9)),
                isLoading = false,
            ),
        )

        composeRule.onNodeWithContentDescription("Europe: 90 percent, 10 rounds")
            .assertIsDisplayed()
    }

    @Test
    fun showsBothStreaksSideBySide() {
        setContent(
            StatisticsUiState(
                overall = OverallStats(total = 12, correct = 9),
                streaks = Streaks(current = 4, longest = 11),
                isLoading = false,
            ),
        )

        composeRule.onNodeWithText("Current streak").assertIsDisplayed()
        composeRule.onNodeWithText("4").assertIsDisplayed()
        composeRule.onNodeWithText("Best streak").assertIsDisplayed()
        composeRule.onNodeWithText("11").assertIsDisplayed()
    }

    @Test
    fun leavesOutTheRegionSectionUntilThereIsARegionToShow() {
        setContent(
            StatisticsUiState(
                overall = OverallStats(total = 1, correct = 1),
                isLoading = false,
            ),
        )

        composeRule.onNodeWithText("Accuracy by region").assertDoesNotExist()
    }
}
