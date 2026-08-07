package com.example.geolearn.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.data.local.preferences.UserPreferencesDataSource
import com.example.geolearn.domain.repository.CountryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Outcome of the most recent manual refresh, shown inline under the button */
sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Running : SyncStatus
    data class Succeeded(val countryCount: Int) : SyncStatus
    data class Failed(val error: AppError) : SyncStatus
}

data class SettingsUiState(
    val lastSyncedAtMillis: Long = 0L,
    val syncStatus: SyncStatus = SyncStatus.Idle,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val countryRepository: CountryRepository,
    private val preferences: UserPreferencesDataSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.lastCountrySyncAt.collect { millis ->
                _uiState.update { it.copy(lastSyncedAtMillis = millis) }
            }
        }
    }

    /** Always forced: the point of the button is to refresh now, not to consult the TTL. */
    fun refreshCountries() {
        if (_uiState.value.syncStatus is SyncStatus.Running) return

        viewModelScope.launch {
            _uiState.update { it.copy(syncStatus = SyncStatus.Running) }
            val status = when (val result = countryRepository.sync(force = true)) {
                is AppResult.Success -> SyncStatus.Succeeded(result.data)
                is AppResult.Failure -> SyncStatus.Failed(result.error)
            }
            _uiState.update { it.copy(syncStatus = status) }
        }
    }
}
