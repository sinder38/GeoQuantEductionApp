package com.example.geolearn.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.repository.CountryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AtlasState {
    data object Idle : AtlasState
    data object Syncing : AtlasState
    data class Ready(val countryCount: Int) : AtlasState
    data class Failed(val error: AppError) : AtlasState
}

/** Keeps the local country cache fresh; every screen that needs the atlas watches this */
@HiltViewModel
class AtlasSyncViewModel @Inject constructor(
    private val countryRepository: CountryRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<AtlasState>(AtlasState.Idle)
    val state: StateFlow<AtlasState> = _state.asStateFlow()

    init {
        sync()
    }

    /** force=true bypasses the cache TTL, used by the manual refresh button in Settings */
    fun sync(force: Boolean = false) {
        if (_state.value is AtlasState.Syncing) return

        viewModelScope.launch {
            _state.value = AtlasState.Syncing
            _state.value = when (val result = countryRepository.sync(force)) {
                is AppResult.Success -> AtlasState.Ready(result.data)
                is AppResult.Failure -> AtlasState.Failed(result.error)
            }
        }
    }
}
