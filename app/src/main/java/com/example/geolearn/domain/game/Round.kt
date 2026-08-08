package com.example.geolearn.domain.game

import com.example.geolearn.domain.model.GameMode
import com.example.geolearn.domain.model.Country

sealed interface RoundOutcome {

    val score: Int

    data object InProgress : RoundOutcome {
        override val score: Int get() = 0
    }

    data class Solved(override val score: Int) : RoundOutcome

    /** The answer was given away, by asking or by running out of attempts */
    data class Revealed(override val score: Int = 0) : RoundOutcome
}

/** One playthrough of a mystery country */
data class Round(
    val mode: GameMode,
    /** Identifies the daily challenge. play history for practice rounds */
    val epochDay: Long,
    val target: Country,
    val clues: List<Clue>,
    val cluesRevealed: Int = 1,
    val attempts: Int = 0,
    /** alpha-2 codes already guessed and wrong */
    val wrongGuesses: List<String> = emptyList(),
    val outcome: RoundOutcome = RoundOutcome.InProgress,
) {

    val isOver: Boolean get() = outcome != RoundOutcome.InProgress

    val isSolved: Boolean get() = outcome is RoundOutcome.Solved

    /** Everything once the round is over, otherwise only what has been paid for */
    val displayedClues: List<Clue>
        get() = if (isOver) clues else clues.take(cluesRevealed.coerceIn(0, clues.size))

    val hasHiddenClues: Boolean get() = cluesRevealed < clues.size

    val attemptsRemaining: Int get() = (Scoring.MAX_ATTEMPTS - attempts).coerceAtLeast(0)

    /** What the round pays out if the next guess is right */
    val scoreOnNextGuess: Int get() = Scoring.score(cluesRevealed, attempts)

    fun revealNextClue(): Round =
        if (isOver || !hasHiddenClues) this else copy(cluesRevealed = cluesRevealed + 1)

    /** applies a guess */
    fun withGuess(guess: Country): Round {
        if (isOver) return this

        if (guess.alpha2 == target.alpha2) {
            return copy(outcome = RoundOutcome.Solved(Scoring.score(cluesRevealed, attempts)))
        }

        val next = copy(
            attempts = attempts + 1,
            wrongGuesses = wrongGuesses + guess.alpha2,
        )
        return if (next.attempts >= Scoring.MAX_ATTEMPTS) {
            next.copy(outcome = RoundOutcome.Revealed())
        } else {
            next
        }
    }

    fun givenUp(): Round = if (isOver) this else copy(outcome = RoundOutcome.Revealed())
}
