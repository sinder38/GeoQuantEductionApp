package com.example.geolearn.ui.account

import com.example.geolearn.testing.country
import com.example.geolearn.testing.exploredCountry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploredMapTest {

    private val portugal = country("PT", commonName = "Portugal", region = "Europe")
    private val spain = country("ES", commonName = "Spain", region = "Europe")
    private val japan = country("JP", commonName = "Japan", region = "Asia")

    @Test
    fun `the whole atlas shows up, not just the countries already played`() {
        val map = buildExploredMap(
            countries = listOf(portugal, spain, japan),
            explored = listOf(exploredCountry("PT", commonName = "Portugal")),
        )

        assertEquals(3, map.sumOf { it.total })
    }

    @Test
    fun `a country guessed right is mastered, one only ever seen is not`() {
        val map = buildExploredMap(
            countries = listOf(portugal, spain),
            explored = listOf(
                exploredCountry("PT", timesCorrect = 1),
                exploredCountry("ES", timesSeen = 3, timesCorrect = 0),
            ),
        )

        val europe = map.single()
        assertEquals(ExploreStatus.MASTERED, europe.entries.first { it.alpha2 == "PT" }.status)
        assertEquals(ExploreStatus.SEEN, europe.entries.first { it.alpha2 == "ES" }.status)
    }

    @Test
    fun `a country never played is unseen`() {
        val map = buildExploredMap(countries = listOf(portugal), explored = emptyList())

        assertEquals(ExploreStatus.UNSEEN, map.single().entries.single().status)
    }

    @Test
    fun `history for a country the atlas no longer carries is simply dropped`() {
        // A sync can retire a code; that must not invent a country in the map.
        val map = buildExploredMap(
            countries = listOf(portugal),
            explored = listOf(exploredCountry("AN", commonName = "Netherlands Antilles")),
        )

        assertEquals(listOf("PT"), map.single().entries.map { it.alpha2 })
    }

    @Test
    fun `regions are alphabetical and countries within them too`() {
        val map = buildExploredMap(
            countries = listOf(spain, japan, portugal),
            explored = emptyList(),
        )

        assertEquals(listOf("Asia", "Europe"), map.map { it.region })
        assertEquals(
            listOf("Portugal", "Spain"),
            map.first { it.region == "Europe" }.entries.map { it.commonName },
        )
    }

    @Test
    fun `countries with no region are grouped at the end`() {
        val nowhere = country("AQ", commonName = "Antarctica", region = "")

        val map = buildExploredMap(countries = listOf(nowhere, japan), explored = emptyList())

        assertEquals(listOf("Asia", ""), map.map { it.region })
    }

    @Test
    fun `a region counts only its mastered countries towards progress`() {
        val map = buildExploredMap(
            countries = listOf(portugal, spain),
            explored = listOf(
                exploredCountry("PT", timesCorrect = 2),
                exploredCountry("ES", timesSeen = 4, timesCorrect = 0),
            ),
        )

        val europe = map.single()
        assertEquals(1, europe.masteredCount)
        assertEquals(2, europe.total)
    }

    @Test
    fun `an empty atlas produces no regions at all`() {
        assertTrue(buildExploredMap(countries = emptyList(), explored = emptyList()).isEmpty())
    }
}
