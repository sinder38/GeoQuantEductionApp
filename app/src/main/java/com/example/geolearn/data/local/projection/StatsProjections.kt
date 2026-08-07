package com.example.geolearn.data.local.projection

import androidx.room.ColumnInfo

/** Accuracy for one region */
data class RegionAccuracy(
    @ColumnInfo(name = "region") val region: String,
    @ColumnInfo(name = "total") val total: Int,
    @ColumnInfo(name = "correct") val correct: Int,
) {
    val accuracy: Float get() = if (total == 0) 0f else correct.toFloat() / total
}

/** Stat counters for stats screen */
data class OverallStats(
    @ColumnInfo(name = "total") val total: Int = 0,
    @ColumnInfo(name = "correct") val correct: Int = 0,
    @ColumnInfo(name = "best_score") val bestScore: Int = 0,
    @ColumnInfo(name = "total_score") val totalScore: Int = 0,
) {
    val accuracy: Float get() = if (total == 0) 0f else correct.toFloat() / total
}

/** stats about a country the player has answered at least once */
data class ExploredCountry(
    @ColumnInfo(name = "alpha2") val alpha2: String,
    @ColumnInfo(name = "common_name") val commonName: String,
    @ColumnInfo(name = "region") val region: String,
    @ColumnInfo(name = "flag_emoji") val flagEmoji: String,
    @ColumnInfo(name = "times_seen") val timesSeen: Int,
    @ColumnInfo(name = "times_correct") val timesCorrect: Int,
    @ColumnInfo(name = "last_played_at") val lastPlayedAt: Long,
) {
    val isMastered: Boolean get() = timesCorrect > 0
}

/** One day on which the player won at least one round, used for streaks */
data class PlayedDay(
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "solved") val solved: Int,
)
