package com.example.geolearn.domain.game

/**
 * How a round is worth points.
 *
 * A round opens on one free clue and [BASE_SCORE] points. Asking for another clue and guessing
 * wrong are both paid for, at different rates, so that a stuck player always has the cheaper
 * option of buying information rather than firing blind.
 */
object Scoring {

    /** What a round is worth when solved on the opening clue, first try */
    const val BASE_SCORE = 100

    /** Charged per extra clue asked for */
    const val CLUE_PENALTY = 8

    const val WRONG_GUESS_PENALTY = 10

    /** Wrong guesses allowed before the answer is given away */
    const val MAX_ATTEMPTS = 5

    /**
     * A round solved right now is worth this.
     *
     * @param cluesRevealed how many clues are on screen, the opening one included
     * @param attempts wrong guesses so far
     */
    fun score(cluesRevealed: Int, attempts: Int): Int {
        val clueCost = (cluesRevealed - 1).coerceAtLeast(0) * CLUE_PENALTY
        val guessCost = attempts.coerceAtLeast(0) * WRONG_GUESS_PENALTY
        return (BASE_SCORE - clueCost - guessCost).coerceAtLeast(0)
    }
}
