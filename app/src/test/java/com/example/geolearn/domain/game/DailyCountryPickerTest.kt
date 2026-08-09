package com.example.geolearn.domain.game

import com.example.geolearn.testing.country
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DailyCountryPickerTest {

    private val world = ('A'..'Z').flatMap { first ->
        ('A'..'J').map { second -> country("$first$second") }
    }

    @Test
    fun `the same day always yields the same country`() {
        val first = DailyCountryPicker.pickForDay(world, epochDay = 20_000)
        val second = DailyCountryPicker.pickForDay(world, epochDay = 20_000)

        assertEquals(first, second)
    }

    @Test
    fun `row order does not change the pick`() {
        // SQLite promises nothing about the order rows come back in, so the picker sorts first.
        val shuffled = world.shuffled(Random(7))

        assertEquals(
            DailyCountryPicker.pickForDay(world, epochDay = 20_000),
            DailyCountryPicker.pickForDay(shuffled, epochDay = 20_000),
        )
    }

    @Test
    fun `consecutive days do not all land on the same country`() {
        val picks = (20_000L..20_030L).map { day ->
            DailyCountryPicker.pickForDay(world, epochDay = day)?.alpha2
        }

        // Not a distribution test, just a guard against a seed that collapses to a constant.
        assertTrue("only ${picks.distinct().size} distinct picks", picks.distinct().size > 20)
    }

    @Test
    fun `a recently used country is passed over`() {
        val day = 20_000L
        val wouldPick = requireNotNull(DailyCountryPicker.pickForDay(world, day))

        val actual = DailyCountryPicker.pickForDay(world, day, recentlyUsed = setOf(wouldPick.alpha2))

        assertNotEquals(wouldPick.alpha2, actual?.alpha2)
    }

    @Test
    fun `once everything has been used it repeats rather than giving up`() {
        val everything = world.map { it.alpha2 }.toSet()

        val picked = DailyCountryPicker.pickForDay(world, epochDay = 20_000, recentlyUsed = everything)

        assertTrue(picked in world)
    }

    @Test
    fun `an empty atlas yields nothing`() {
        assertNull(DailyCountryPicker.pickForDay(emptyList(), epochDay = 20_000))
        assertNull(DailyCountryPicker.pick(emptyList(), Random(1)))
    }

    @Test
    fun `a single candidate is always the answer`() {
        val only = listOf(country("PT"))

        assertEquals("PT", DailyCountryPicker.pickForDay(only, epochDay = 1)?.alpha2)
        assertEquals("PT", DailyCountryPicker.pick(only, Random(1), exclude = setOf("PT"))?.alpha2)
    }

    @Test
    fun `practice picks vary as the seed moves on`() {
        val picks = (1..30).map { DailyCountryPicker.pick(world, Random(it.toLong()))?.alpha2 }

        assertTrue(picks.distinct().size > 20)
    }
}
