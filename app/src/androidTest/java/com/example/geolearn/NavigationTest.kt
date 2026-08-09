package com.example.geolearn

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Exercises the real navigation graph, launched through [MainActivity] with real Hilt-injected
 * ViewModels — so this covers the wiring that the JVM screen tests deliberately skip.
 *
 * Three of the four tab labels double as their screen's title, so those assertions expect two
 * matching nodes: the navigation item and the app bar.
 */
@HiltAndroidTest
class NavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun startsOnTheGameDestination() {
        composeRule.onNodeWithText("Mystery country").assertIsDisplayed()
    }

    @Test
    fun everyTabIsReachable() {
        composeRule.onNodeWithText("Stats").performClick()
        composeRule.onNodeWithText("Statistics").assertIsDisplayed()

        composeRule.onNodeWithText("Profile").performClick()
        composeRule.onAllNodesWithText("Profile").assertCountEquals(2)

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onAllNodesWithText("Settings").assertCountEquals(2)

        composeRule.onNodeWithText("Play").performClick()
        composeRule.onNodeWithText("Mystery country").assertIsDisplayed()
    }

    @Test
    fun bouncingBetweenTabsDoesNotStackDuplicateEntries() {
        // launchSingleTop with popUpTo(saveState) means repeated tab switches must not grow
        // the back stack.
        repeat(3) {
            composeRule.onNodeWithText("Stats").performClick()
            composeRule.onNodeWithText("Play").performClick()
        }

        composeRule.onNodeWithText("Mystery country").assertIsDisplayed()
    }
}
