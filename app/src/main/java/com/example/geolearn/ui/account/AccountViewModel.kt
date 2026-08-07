package com.example.geolearn.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geolearn.domain.repository.CountryRepository
import com.example.geolearn.domain.repository.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AccountUiState(
    val displayName: String = "",
    val masteredCount: Int = 0,
    val exploredCount: Int = 0,
    val totalCountries: Int = 0,
) {
    val explorationProgress: Float
        get() = if (totalCountries == 0) 0f else masteredCount.toFloat() / totalCountries
}

/**
 * The local explorer profile
 */
@HiltViewModel
class AccountViewModel @Inject constructor(
    statsRepository: StatsRepository,
    countryRepository: CountryRepository,
) : ViewModel() {

    val uiState: StateFlow<AccountUiState> = combine(
        statsRepository.observeMasteredCount(),
        statsRepository.observeExploredCountries().map { it.size },
        countryRepository.observeCountries().map { it.size },
    ) { mastered, explored, total ->
        AccountUiState(
            masteredCount = mastered,
            exploredCount = explored,
            totalCountries = total,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AccountUiState(),
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
