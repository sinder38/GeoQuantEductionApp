package com.example.geolearn.domain.repository

import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.game.Round

/** Sets up rounds and records how they went */
interface GameRepository {

    suspend fun dailyRound(): AppResult<Round>

    /** A fresh practice round */
    suspend fun practiceRound(exclude: Set<String>): AppResult<Round>

    /** Persists an unfinished daily challenge */
    suspend fun saveProgress(round: Round)

    /** Writes a finished round into the play history that the statistics are derived from */
    suspend fun recordResult(round: Round)
}
