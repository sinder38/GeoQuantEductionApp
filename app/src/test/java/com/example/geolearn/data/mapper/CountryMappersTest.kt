package com.example.geolearn.data.mapper

import com.example.geolearn.data.remote.countries.dto.CapitalDto
import com.example.geolearn.data.remote.countries.dto.CodesDto
import com.example.geolearn.data.remote.countries.dto.CoordinatesDto
import com.example.geolearn.data.remote.countries.dto.CountriesEnvelopeDto
import com.example.geolearn.data.remote.countries.dto.CountryDto
import com.example.geolearn.data.remote.countries.dto.NamesDto
import com.example.geolearn.testing.loadFixture
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryMappersTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private fun page(name: String): List<CountryDto> =
        json.decodeFromString<CountriesEnvelopeDto>(loadFixture(name)).data.objects

    @Test
    fun `drops records with no ISO code`() {
        // Abkhazia is a real entry in the v5 dataset with empty alpha_2/alpha_3 and no flag.
        val abkhazia = page("countries_page1.json").first { it.names.common == "Abkhazia" }

        assertNull(abkhazia.toEntityOrNull())
    }

    @Test
    fun `keeps usable records and maps their fields`() {
        val germany = page("countries_page1.json").first { it.codes.alpha2 == "DE" }

        val entity = requireNotNull(germany.toEntityOrNull())

        assertEquals("DE", entity.alpha2)
        assertEquals("DEU", entity.alpha3)
        assertEquals("Germany", entity.commonName)
        assertEquals("Europe", entity.region)
        assertEquals("Europe", entity.continent)
        assertTrue(entity.isUnMember)
        assertFalse(entity.landlocked)
        assertTrue(entity.population > 0)
        assertTrue(entity.flagPngUrl.isNotEmpty())
        assertEquals(9, entity.borders.size)
        assertTrue(entity.borders.all { it.length == 3 && it == it.uppercase() })
    }

    @Test
    fun `an island country maps to an empty border list rather than null`() {
        val japan = page("countries_page1.json").first { it.codes.alpha2 == "JP" }

        assertEquals(emptyList<String>(), requireNotNull(japan.toEntityOrNull()).borders)
    }

    @Test
    fun `keeps every capital, and the primary one comes first`() {
        // South Africa lists Pretoria, Cape Town and Bloemfontein.
        val southAfrica = page("countries_page2.json").first { it.codes.alpha2 == "ZA" }

        val country = requireNotNull(southAfrica.toEntityOrNull()).toDomain()

        assertEquals(3, country.capitals.size)
        assertEquals("Pretoria", country.primaryCapital?.name)
        country.capitals.forEach {
            assertTrue("${it.name} has no coordinates", it.latitude != 0.0 || it.longitude != 0.0)
        }
    }

    @Test
    fun `drops capitals that have no coordinates, since weather cannot be read for them`() {
        val dto = CountryDto(
            names = NamesDto(common = "Testland", official = "Republic of Testland"),
            codes = CodesDto(alpha2 = "tl", alpha3 = "tld"),
            capitals = listOf(
                CapitalDto("Nowhere", CoordinatesDto(lat = null, lng = null)),
                CapitalDto("Somewhere", CoordinatesDto(lat = 1.0, lng = 2.0)),
            ),
        )

        val entity = requireNotNull(dto.toEntityOrNull())

        assertEquals(1, entity.capitals.size)
        assertEquals("Somewhere", entity.capitals.single().name)
    }

    @Test
    fun `normalises ISO codes to upper case so lookups by code are consistent`() {
        val dto = CountryDto(
            names = NamesDto(common = "Testland"),
            codes = CodesDto(alpha2 = "tl", alpha3 = "tld"),
        )

        val entity = requireNotNull(dto.toEntityOrNull())

        assertEquals("TL", entity.alpha2)
        assertEquals("TLD", entity.alpha3)
    }

    @Test
    fun `falls back to the common name when no official name is given`() {
        val dto = CountryDto(
            names = NamesDto(common = "Testland", official = ""),
            codes = CodesDto(alpha2 = "TL", alpha3 = "TLD"),
        )

        assertEquals("Testland", requireNotNull(dto.toEntityOrNull()).officialName)
    }

    @Test
    fun `accepted names cover the common, official and alternate spellings`() {
        val germany = page("countries_page1.json").first { it.codes.alpha2 == "DE" }

        val accepted = requireNotNull(germany.toEntityOrNull()).toDomain().acceptedNames

        assertTrue(accepted.contains("Germany"))
        assertTrue(accepted.contains("Federal Republic of Germany"))
    }

    @Test
    fun `every usable record in the fixtures survives a round trip to the domain model`() {
        val entities = (page("countries_page1.json") + page("countries_page2.json"))
            .mapNotNull { it.toEntityOrNull() }

        // Four of the five fixture records are usable; Abkhazia is not.
        assertEquals(4, entities.size)
        entities.forEach { entity ->
            val country = entity.toDomain()
            assertEquals(entity.alpha2, country.alpha2)
            assertEquals(entity.commonName, country.commonName)
            assertEquals(entity.capitals.size, country.capitals.size)
            assertNotNull(country.primaryCapital)
        }
    }
}
