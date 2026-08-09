package com.example.geolearn.domain.game

import com.example.geolearn.domain.model.GameMode
import com.example.geolearn.testing.country
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rules of a round: what a move costs, and what ends it */
class RoundTest {

    private val target = country("PT", commonName = "Portugal")
    private val other = country("ES", commonName = "Spain")

    private fun round() = Round(
        mode = GameMode.DAILY,
        epochDay = 100,
        target = target,
        clues = buildClues(target, weather = null, neighbours = listOf("Spain")),
    )

    @Test
    fun `a round opens on one clue and the full score`() {
        val round = round()

        assertEquals(1, round.cluesRevealed)
        assertEquals(1, round.displayedClues.size)
        assertEquals(Scoring.BASE_SCORE, round.scoreOnNextGuess)
        assertEquals(Scoring.MAX_ATTEMPTS, round.attemptsRemaining)
        assertFalse(round.isOver)
    }

    @Test
    fun `each extra clue costs points and shows one more card`() {
        val round = round().revealNextClue().revealNextClue()

        assertEquals(3, round.displayedClues.size)
        assertEquals(Scoring.BASE_SCORE - 2 * Scoring.CLUE_PENALTY, round.scoreOnNextGuess)
    }

    @Test
    fun `revealing stops at the last clue instead of running off the end`() {
        var round = round()
        repeat(round.clues.size + 5) { round = round.revealNextClue() }

        assertEquals(round.clues.size, round.cluesRevealed)
        assertFalse(round.hasHiddenClues)
    }

    @Test
    fun `a right answer banks what the round was worth at that moment`() {
        val round = round().revealNextClue().withGuess(target)

        assertTrue(round.isSolved)
        assertEquals(Scoring.BASE_SCORE - Scoring.CLUE_PENALTY, round.outcome.score)
    }

    @Test
    fun `a wrong answer costs points and is remembered so it cannot be repeated for free`() {
        val round = round().withGuess(other)

        assertFalse(round.isOver)
        assertEquals(1, round.attempts)
        assertEquals(listOf("ES"), round.wrongGuesses)
        assertEquals(Scoring.BASE_SCORE - Scoring.WRONG_GUESS_PENALTY, round.scoreOnNextGuess)
    }

    @Test
    fun `running out of guesses ends the round with nothing`() {
        var round = round()
        repeat(Scoring.MAX_ATTEMPTS) { round = round.withGuess(other) }

        assertTrue(round.isOver)
        assertFalse(round.isSolved)
        assertEquals(0, round.outcome.score)
        assertEquals(0, round.attemptsRemaining)
    }

    @Test
    fun `giving up scores nothing but is still a finished round`() {
        val round = round().givenUp()

        assertTrue(round.isOver)
        assertFalse(round.isSolved)
        assertEquals(0, round.outcome.score)
    }

    @Test
    fun `a finished round ignores every further move`() {
        val finished = round().withGuess(target)

        assertEquals(finished, finished.withGuess(other))
        assertEquals(finished, finished.revealNextClue())
        assertEquals(finished, finished.givenUp())
    }

    @Test
    fun `a finished round shows every clue, including the ones never paid for`() {
        val round = round().givenUp()

        assertEquals(1, round.cluesRevealed)
        // The answer is out; withholding the rest would only be annoying.
        assertEquals(round.clues.size, round.displayedClues.size)
    }

    @Test
    fun `a solvable round always pays out something`() {
        // The worst case that can still be solved: every clue bought, and one guess short of
        // being thrown out. If this ever floors to zero the scoring has stopped rewarding a win.
        var round = round()
        repeat(round.clues.size - 1) { round = round.revealNextClue() }
        repeat(Scoring.MAX_ATTEMPTS - 1) { round = round.withGuess(other) }

        val solved = round.withGuess(target)

        assertTrue(solved.isSolved)
        assertTrue("worst-case win scored ${solved.outcome.score}", solved.outcome.score > 0)
    }

    @Test
    fun `the score never goes negative`() {
        assertEquals(0, Scoring.score(cluesRevealed = 50, attempts = 50))
    }
}
