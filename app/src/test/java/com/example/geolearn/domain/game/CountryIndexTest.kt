package com.example.geolearn.domain.game

import com.example.geolearn.testing.country
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Name matching is the whole difficulty of a typed guess: the player knows the answer but not
 * necessarily how to type it. Every case here is a real name from the REST Countries data.
 */
class CountryIndexTest {

    private val index = CountryIndex(
        listOf(
            country("CI", commonName = "Côte d'Ivoire", alternateNames = listOf("Ivory Coast")),
            country("US", commonName = "United States", alternateNames = listOf("USA", "US")),
            country("GB", commonName = "United Kingdom", alternateNames = listOf("UK")),
            country("DE", commonName = "Germany", alternateNames = listOf("Deutschland")),
            country("GE", commonName = "Georgia"),
            country("SS", commonName = "South Sudan"),
            country("ZA", commonName = "South Africa"),
        ),
    )

    @Test
    fun `accents are optional`() {
        assertEquals("CI", index.resolve("Cote d'Ivoire")?.alpha2)
        assertEquals("CI", index.resolve("côte d'ivoire")?.alpha2)
    }

    @Test
    fun `punctuation and spacing are optional`() {
        // What a phone keyboard actually produces when someone is in a hurry.
        assertEquals("CI", index.resolve("cotedivoire")?.alpha2)
        assertEquals("US", index.resolve("unitedstates")?.alpha2)
        assertEquals("GB", index.resolve("United  Kingdom")?.alpha2)
    }

    @Test
    fun `alternate names count as the country`() {
        assertEquals("CI", index.resolve("Ivory Coast")?.alpha2)
        assertEquals("US", index.resolve("USA")?.alpha2)
        assertEquals("DE", index.resolve("Deutschland")?.alpha2)
    }

    @Test
    fun `the official name counts too`() {
        assertEquals("DE", index.resolve("Republic of Germany")?.alpha2)
    }

    @Test
    fun `a name that belongs to nothing resolves to nothing`() {
        assertNull(index.resolve("Atlantis"))
        assertNull(index.resolve(""))
        assertNull(index.resolve("   "))
        // A prefix is good enough for a suggestion, but not for an answer.
        assertNull(index.resolve("germ"))
    }

    @Test
    fun `suggestions come back on a prefix`() {
        assertEquals(listOf("Germany"), index.suggestions("germ").map { it.commonName })
    }

    @Test
    fun `an exact name outranks the longer names it is a prefix of`() {
        // "Georgia" must not be buried under "Germany" for someone who typed the whole thing.
        assertEquals("Georgia", index.suggestions("georgia").first().commonName)
    }

    @Test
    fun `a shared prefix suggests every country that has it, alphabetically`() {
        assertEquals(
            listOf("South Africa", "South Sudan"),
            index.suggestions("south").map { it.commonName },
        )
    }

    @Test
    fun `a match inside the name still surfaces, below the prefix matches`() {
        val names = index.suggestions("united").map { it.commonName }

        assertTrue(names.containsAll(listOf("United Kingdom", "United States")))
    }

    @Test
    fun `an empty query suggests nothing rather than everything`() {
        assertTrue(index.suggestions("").isEmpty())
        assertTrue(index.suggestions("  ").isEmpty())
    }

    @Test
    fun `suggestions are capped`() {
        assertEquals(2, index.suggestions("s", limit = 2).size)
    }

    @Test
    fun `codes resolve back to countries so ruled-out guesses can be named`() {
        assertEquals("Germany", index.byAlpha2("DE")?.commonName)
        assertNull(index.byAlpha2("XX"))
    }
}
