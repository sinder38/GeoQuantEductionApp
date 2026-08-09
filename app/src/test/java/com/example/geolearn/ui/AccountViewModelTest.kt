package com.example.geolearn.ui

import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.testing.FakeCountryRepository
import com.example.geolearn.testing.FakePreferencesRepository
import com.example.geolearn.testing.FakeStatsRepository
import com.example.geolearn.testing.country
import com.example.geolearn.testing.exploredCountry
import com.example.geolearn.ui.account.AccountViewModel
import com.example.geolearn.ui.account.ExploreStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {

    private val portugal = country("PT", commonName = "Portugal", region = "Europe")
    private val spain = country("ES", commonName = "Spain", region = "Europe")
    private val japan = country("JP", commonName = "Japan", region = "Asia")

    private val atlas = FakeCountryRepository(listOf(portugal, spain, japan))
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

    /** WhileSubscribed does nothing without a collector, so every test needs one */
    private fun TestScope.model(): AccountViewModel {
        val model = AccountViewModel(preferences, stats, atlas)
        backgroundScope.launch(Dispatchers.Unconfined) { model.uiState.collect {} }
        return model
    }

    @Test
    fun `a fresh profile has no name and nothing explored`() = runTest {
        val state = model().uiState.value

        assertEquals("", state.displayName)
        assertEquals(0, state.masteredCount)
        assertEquals(0f, state.explorationProgress, TOLERANCE)
    }

    @Test
    fun `the saved name is read back`() = runTest {
        preferences.setDisplayName("Sinder")

        assertEquals("Sinder", model().uiState.value.displayName)
    }

    @Test
    fun `a new name is written and comes straight back`() = runTest {
        val model = model()

        model.setDisplayName("Sinder")

        assertEquals("Sinder", model.uiState.value.displayName)
    }

    @Test
    fun `the map covers the whole atlas, grouped by region`() = runTest {
        val state = model().uiState.value

        assertEquals(listOf("Asia", "Europe"), state.regions.map { it.region })
        assertEquals(3, state.totalCountries)
    }

    @Test
    fun `progress is mastered countries over the whole atlas`() = runTest {
        stats.mastered.value = 1
        stats.explored.value = listOf(exploredCountry("PT", commonName = "Portugal"))

        val state = model().uiState.value

        assertEquals(1f / 3f, state.explorationProgress, TOLERANCE)
    }

    @Test
    fun `progress is zero before the atlas arrives, not a divide by zero`() = runTest {
        val empty = FakeCountryRepository()
        val model = AccountViewModel(preferences, stats, empty)
        backgroundScope.launch(Dispatchers.Unconfined) { model.uiState.collect {} }

        assertEquals(0f, model.uiState.value.explorationProgress, TOLERANCE)
    }

    @Test
    fun `playing a country marks it on the map without a restart`() = runTest {
        val model = model()
        assertEquals(
            ExploreStatus.UNSEEN,
            model.uiState.value.regions.first { it.region == "Europe" }
                .entries.first { it.alpha2 == "PT" }.status,
        )

        stats.explored.value = listOf(exploredCountry("PT", timesCorrect = 1))

        assertEquals(
            ExploreStatus.MASTERED,
            model.uiState.value.regions.first { it.region == "Europe" }
                .entries.first { it.alpha2 == "PT" }.status,
        )
    }

    @Test
    fun `points earned come from the score total, not the round count`() = runTest {
        stats.overall.value = OverallStats(total = 3, correct = 2, totalScore = 214)

        assertEquals(214, model().uiState.value.overall.totalScore)
    }

    @Test
    fun `a sync that adds countries widens the map`() = runTest {
        val model = model()
        assertEquals(3, model.uiState.value.totalCountries)

        atlas.setCountries(listOf(portugal, spain, japan, country("KE", region = "Africa")))

        assertEquals(4, model.uiState.value.totalCountries)
    }

    private companion object {
        const val TOLERANCE = 0.0001f
    }
}
