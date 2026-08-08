package com.example.geolearn.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.model.Difficulty
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.domain.model.ThemeMode
import com.example.geolearn.domain.model.UserPreferences
import com.example.geolearn.domain.repository.CountryRepository
import com.example.geolearn.domain.repository.PreferencesRepository
import com.example.geolearn.domain.repository.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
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
    val preferences: UserPreferences = UserPreferences(),
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val countryCount: Int = 0,
    val progressWasReset: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val countryRepository: CountryRepository,
    private val statsRepository: StatsRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.preferences.collect { stored ->
                _uiState.update { it.copy(preferences = stored) }
            }
        }
        viewModelScope.launch {
            countryRepository.observeCountries().map { it.size }.collect { count ->
                _uiState.update { it.copy(countryCount = count) }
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

    fun setDifficulty(difficulty: Difficulty) {
        viewModelScope.launch { preferences.setDifficulty(difficulty) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferences.setDynamicColor(enabled) }
    }

    fun setMeasurementSystem(system: MeasurementSystem) {
        viewModelScope.launch { preferences.setMeasurementSystem(system) }
    }

    /** Play history only. The atlas and the player's settings are left alone */
    fun resetProgress() {
        viewModelScope.launch {
            statsRepository.resetProgress()
            _uiState.update { it.copy(progressWasReset = true) }
        }
    }
}
