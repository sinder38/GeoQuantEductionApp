package com.example.geolearn.domain.model

/** Consecutive days played, now and at the player's best */
data class Streaks(
    val current: Int = 0,
    val longest: Int = 0,
)
