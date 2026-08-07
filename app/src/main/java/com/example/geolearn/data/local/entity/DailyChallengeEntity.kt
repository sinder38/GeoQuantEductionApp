package com.example.geolearn.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** The state of daily mystery country  */
@Entity(tableName = "daily_challenges")
data class DailyChallengeEntity(
    /** Local date as an epoch day */
    @PrimaryKey
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "target_alpha2") val targetAlpha2: String,
    @ColumnInfo(name = "clues_revealed") val cluesRevealed: Int = 1,
    @ColumnInfo(name = "attempts") val attempts: Int = 0,
    /** Meta */
    @ColumnInfo(name = "wrong_guesses") val wrongGuesses: List<String> = emptyList(),
    @ColumnInfo(name = "completed") val completed: Boolean = false,
    @ColumnInfo(name = "solved") val solved: Boolean = false,
    @ColumnInfo(name = "score") val score: Int = 0,
)
