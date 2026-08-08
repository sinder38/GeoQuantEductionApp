package com.example.geolearn.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geolearn.domain.model.ThemeMode
import com.example.geolearn.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class Appearance(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
)

/** Only the part of the preferences the activity needs to pick a colour scheme */
@HiltViewModel
class AppearanceViewModel @Inject constructor(
    preferences: PreferencesRepository,
) : ViewModel() {

    val appearance: StateFlow<Appearance> = preferences.preferences
        .map { Appearance(themeMode = it.themeMode, dynamicColor = it.dynamicColor) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = Appearance(),
        )
}
