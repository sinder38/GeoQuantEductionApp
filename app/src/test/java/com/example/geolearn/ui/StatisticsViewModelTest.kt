package com.example.geolearn.ui

import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.data.local.projection.RegionAccuracy
import com.example.geolearn.domain.model.Streaks
import com.example.geolearn.testing.FakeStatsRepository
import com.example.geolearn.ui.statistics.StatisticsUiState
import com.example.geolearn.ui.statistics.StatisticsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
class StatisticsViewModelTest {

    private val stats = FakeStatsRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** WhileSubscribed does nothing without a collector, so every test needs one */
    private fun TestScope.stateOf(): StatisticsUiState {
        val model = StatisticsViewModel(stats)
        backgroundScope.launch(Dispatchers.Unconfined) { model.uiState.collect {} }
        return model.uiState.value
    }

    @Test
    fun `an untouched profile has nothing to show`() = runTest {
        assertFalse(stateOf().hasPlayed)
    }

    @Test
    fun `all four queries land in one state`() = runTest {
        stats.overall.value = OverallStats(total = 9, correct = 6, bestScore = 92, totalScore = 500)
        stats.regions.value = listOf(RegionAccuracy("Europe", total = 5, correct = 4))
        stats.mastered.value = 6
        stats.streaks.value = Streaks(current = 3, longest = 7)

        val state = stateOf()

        assertTrue(state.hasPlayed)
        assertEquals(9, state.overall.total)
        assertEquals(92, state.overall.bestScore)
        assertEquals(listOf("Europe"), state.byRegion.map { it.region })
        assertEquals(6, state.masteredCount)
        assertEquals(Streaks(current = 3, longest = 7), state.streaks)
        assertFalse(state.isLoading)
    }

    @Test
    fun `a round finishing while the screen is open updates it`() = runTest {
        val model = StatisticsViewModel(stats)
        backgroundScope.launch(Dispatchers.Unconfined) { model.uiState.collect {} }
        assertEquals(0, model.uiState.value.overall.total)

        stats.overall.value = OverallStats(total = 1, correct = 1)

        assertEquals(1, model.uiState.value.overall.total)
    }

    @Test
    fun `accuracy is a share of the rounds played`() = runTest {
        stats.overall.value = OverallStats(total = 4, correct = 3)

        assertEquals(0.75f, stateOf().overall.accuracy, TOLERANCE)
    }

    @Test
    fun `accuracy is zero rather than a divide by zero on an empty history`() = runTest {
        assertEquals(0f, stateOf().overall.accuracy, TOLERANCE)
    }

    @Test
    fun `a region with no wins reports zero rather than crashing`() = runTest {
        stats.overall.value = OverallStats(total = 2, correct = 0)
        stats.regions.value = listOf(RegionAccuracy("Africa", total = 2, correct = 0))

        assertEquals(0f, stateOf().byRegion.single().accuracy, TOLERANCE)
    }

    private companion object {
        const val TOLERANCE = 0.0001f
    }
}
