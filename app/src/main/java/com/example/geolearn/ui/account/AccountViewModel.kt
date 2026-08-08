package com.example.geolearn.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.domain.repository.CountryRepository
import com.example.geolearn.domain.repository.PreferencesRepository
import com.example.geolearn.domain.repository.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountUiState(
    val displayName: String = "",
    val overall: OverallStats = OverallStats(),
    val masteredCount: Int = 0,
    val regions: List<ExploredRegion> = emptyList(),
    val isLoading: Boolean = true,
) {
    val totalCountries: Int get() = regions.sumOf { it.total }

    val explorationProgress: Float
        get() = if (totalCountries == 0) 0f else masteredCount.toFloat() / totalCountries
}

/** The local explorer profile and the map of what they have learned */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
    statsRepository: StatsRepository,
    countryRepository: CountryRepository,
) : ViewModel() {

    val uiState: StateFlow<AccountUiState> = combine(
        preferences.preferences.map { it.displayName },
        statsRepository.observeOverallStats(),
        statsRepository.observeMasteredCount(),
        statsRepository.observeExploredCountries(),
        countryRepository.observeCountries(),
    ) { name, overall, mastered, explored, countries ->
        AccountUiState(
            displayName = name,
            overall = overall,
            masteredCount = mastered,
            regions = buildExploredMap(countries, explored),
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AccountUiState(),
    )

    fun setDisplayName(name: String) {
        viewModelScope.launch { preferences.setDisplayName(name) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
