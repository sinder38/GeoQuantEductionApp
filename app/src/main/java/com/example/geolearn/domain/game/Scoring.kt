package com.example.geolearn.domain.game

object Scoring {

    /** What a round is worth when solved on the opening clue */
    const val BASE_SCORE = 100

    const val CLUE_PENALTY = 8

    const val WRONG_GUESS_PENALTY = 10

    /** Wrong guesses allowed */
    const val MAX_ATTEMPTS = 5

    /** A round solved right now is worth this */
    fun score(cluesRevealed: Int, attempts: Int): Int {
        val clueCost = (cluesRevealed - 1).coerceAtLeast(0) * CLUE_PENALTY
        val guessCost = attempts.coerceAtLeast(0) * WRONG_GUESS_PENALTY
        return (BASE_SCORE - clueCost - guessCost).coerceAtLeast(0)
    }
}
