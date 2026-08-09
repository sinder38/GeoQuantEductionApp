package com.example.geolearn.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.data.local.projection.RegionAccuracy
import com.example.geolearn.domain.model.Streaks
import com.example.geolearn.domain.repository.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class StatisticsUiState(
    val overall: OverallStats = OverallStats(),
    val byRegion: List<RegionAccuracy> = emptyList(),
    val masteredCount: Int = 0,
    val streaks: Streaks = Streaks(),
    val isLoading: Boolean = true,
) {
    val hasPlayed: Boolean get() = overall.total > 0
}

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    statsRepository: StatsRepository,
) : ViewModel() {

    /** Combined from four Room queries */
    val uiState: StateFlow<StatisticsUiState> = combine(
        statsRepository.observeOverallStats(),
        statsRepository.observeRegionAccuracy(),
        statsRepository.observeMasteredCount(),
        statsRepository.observeStreaks(),
    ) { overall, byRegion, mastered, streaks ->
        StatisticsUiState(
            overall = overall,
            byRegion = byRegion,
            masteredCount = mastered,
            streaks = streaks,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StatisticsUiState(),
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
