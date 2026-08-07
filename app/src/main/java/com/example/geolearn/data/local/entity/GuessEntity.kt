package com.example.geolearn.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One recorded answer */
@Entity(
    tableName = "guesses",
    // Deliberately no foreign key to `countries`, so that table is a refreshable cache which is
    // cleared and refilled on every sync
    indices = [
        Index("target_alpha2"),
        Index("played_at"),
        Index("region"),
    ],
)
data class GuessEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "target_alpha2") val targetAlpha2: String,
    /** What player answered, null when they gave up */
    @ColumnInfo(name = "guessed_alpha2") val guessedAlpha2: String?,
    @ColumnInfo(name = "correct") val correct: Boolean,
    @ColumnInfo(name = "region") val region: String,
    @ColumnInfo(name = "mode") val mode: GameMode,
    @ColumnInfo(name = "clues_revealed") val cluesRevealed: Int,
    @ColumnInfo(name = "score") val score: Int,
    /** Epoch milliseconds */
    @ColumnInfo(name = "played_at") val playedAt: Long,
)

enum class GameMode {
    /** The once-a-day shared challenge */
    DAILY,

    /** Unlimited free play */
    PRACTICE,
}
