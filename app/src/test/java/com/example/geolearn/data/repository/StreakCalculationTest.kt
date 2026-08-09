package com.example.geolearn.data.repository

import com.example.geolearn.data.repository.StatsRepositoryImpl.Companion.currentStreakOf
import com.example.geolearn.data.repository.StatsRepositoryImpl.Companion.longestStreakOf
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Streaks are the one statistic not expressible as a single aggregate query, so the arithmetic
 * lives in Kotlin and is tested directly. Day numbers are epoch days; "today" is 100.
 */
class StreakCalculationTest {

    private val today = 100L

    @Test
    fun `no history means no streak`() {
        assertEquals(0, currentStreakOf(emptyList(), today))
        assertEquals(0, longestStreakOf(emptyList()))
    }

    @Test
    fun `playing today alone is a streak of one`() {
        assertEquals(1, currentStreakOf(listOf(today), today))
    }

    @Test
    fun `consecutive days ending today accumulate`() {
        assertEquals(4, currentStreakOf(listOf(100L, 99L, 98L, 97L), today))
    }

    @Test
    fun `a streak ending yesterday is still alive`() {
        // The player has not missed a day yet - there is still time to play today.
        assertEquals(3, currentStreakOf(listOf(99L, 98L, 97L), today))
    }

    @Test
    fun `a gap of two days breaks the streak`() {
        assertEquals(0, currentStreakOf(listOf(98L, 97L, 96L), today))
    }

    @Test
    fun `only the most recent run counts towards the current streak`() {
        // A five-day run last month does not extend today's two-day run.
        val days = listOf(100L, 99L, 80L, 79L, 78L, 77L, 76L)
        assertEquals(2, currentStreakOf(days, today))
    }

    @Test
    fun `duplicate days do not inflate the streak`() {
        // Several rounds on one day should still count as one day.
        assertEquals(2, currentStreakOf(listOf(100L, 100L, 99L, 99L, 99L), today))
    }

    @Test
    fun `unordered input is handled`() {
        assertEquals(3, currentStreakOf(listOf(98L, 100L, 99L), today))
    }

    @Test
    fun `longest streak finds the best run anywhere in the history`() {
        val days = listOf(100L, 99L, 80L, 79L, 78L, 77L, 76L, 50L)
        assertEquals(5, longestStreakOf(days))
    }

    @Test
    fun `longest streak of isolated days is one`() {
        assertEquals(1, longestStreakOf(listOf(10L, 20L, 30L)))
    }

    @Test
    fun `longest streak ignores duplicates`() {
        assertEquals(2, longestStreakOf(listOf(10L, 10L, 11L, 11L)))
    }
}
