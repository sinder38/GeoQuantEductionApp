package com.example.geolearn.domain.model

/** Everything the player has chosen, read as one snapshot */
data class UserPreferences(
    val displayName: String = "",
    val difficulty: Difficulty = Difficulty.STANDARD,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
    val lastCountrySyncAt: Long = 0L,
)
