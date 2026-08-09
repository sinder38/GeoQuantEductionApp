package com.example.geolearn.domain.game

import com.example.geolearn.data.local.entity.CapitalPayload
import com.example.geolearn.domain.model.CurrentWeather
import com.example.geolearn.domain.model.WeatherCondition
import com.example.geolearn.testing.country
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClueTest {

    private val weather = CurrentWeather(
        temperatureC = 21.0,
        apparentTemperatureC = 20.0,
        humidityPercent = 60,
        precipitationMm = 0.0,
        windSpeedKmh = 9.0,
        condition = WeatherCondition.CLEAR,
        isDay = true,
        observedAtLocal = "2026-08-07T15:00",
        timezone = "Europe/Lisbon",
        dailyMinC = 15.0,
        dailyMaxC = 26.0,
    )

    @Test
    fun `every kind is dealt, in the declared order`() {
        val clues = buildClues(country("PT"), weather, neighbours = listOf("Spain"))

        assertEquals(ClueKind.entries, clues.map { it.kind })
    }

    @Test
    fun `a failed weather lookup still produces a weather clue`() {
        // The list has to keep its length: `cluesRevealed` is an index into it, so a clue that
        // vanished would shift every later clue and change what a resumed round shows.
        val clues = buildClues(country("PT"), weather = null, neighbours = emptyList())

        assertEquals(ClueKind.entries.size, clues.size)
        assertNull((clues.first() as Clue.Weather).weather)
    }

    @Test
    fun `a country with no borders still gets a neighbours clue`() {
        val clues = buildClues(country("JP"), weather, neighbours = emptyList())

        val neighbours = clues.filterIsInstance<Clue.Neighbours>().single()
        assertTrue(neighbours.names.isEmpty())
    }

    @Test
    fun `hemisphere comes off the latitude`() {
        val north = buildClues(country("IS", latitude = 64.9), weather, emptyList())
        val south = buildClues(country("NZ", latitude = -40.9), weather, emptyList())

        assertEquals(Hemisphere.NORTHERN, north.geography().hemisphere)
        assertEquals(Hemisphere.SOUTHERN, south.geography().hemisphere)
    }

    @Test
    fun `the capital clue names the first capital`() {
        val clues = buildClues(
            country(
                "ZA",
                capitals = listOf(
                    CapitalPayload("Pretoria", -25.7, 28.2),
                    CapitalPayload("Cape Town", -33.9, 18.4),
                ),
            ),
            weather,
            emptyList(),
        )

        assertEquals(
            "Pretoria",
            clues.filterIsInstance<Clue.CapitalCity>().single().name,
        )
    }

    @Test
    fun `a country with no capital gets an empty capital clue rather than none`() {
        val clues = buildClues(country("AQ", capitals = emptyList()), weather, emptyList())

        assertEquals(ClueKind.entries.size, clues.size)
        assertEquals("", clues.filterIsInstance<Clue.CapitalCity>().single().name)
    }

    private fun List<Clue>.geography() = filterIsInstance<Clue.Geography>().single()
}
