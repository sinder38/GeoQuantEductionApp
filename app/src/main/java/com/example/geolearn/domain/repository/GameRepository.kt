package com.example.geolearn.domain.repository

import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.game.Round

/** Sets up rounds and records how they went */
interface GameRepository {

    /**
     * Today's challenge: resumed from disk if it has already been started, otherwise drawn and
     * committed so the same country is served for the rest of the day.
     */
    suspend fun dailyRound(): AppResult<Round>

    /**
     * A fresh practice round.
     *
     * @param exclude countries already served in this sitting, avoided where possible
     */
    suspend fun practiceRound(exclude: Set<String>): AppResult<Round>

    /** Persists an unfinished daily challenge. A no-op for practice, which is not resumable */
    suspend fun saveProgress(round: Round)

    /** Writes a finished round into the play history that the statistics are derived from */
    suspend fun recordResult(round: Round)
}
