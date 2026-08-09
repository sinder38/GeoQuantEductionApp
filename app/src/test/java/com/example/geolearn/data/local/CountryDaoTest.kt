package com.example.geolearn.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.geolearn.data.local.dao.CountryDao
import com.example.geolearn.data.local.entity.CapitalPayload
import com.example.geolearn.testing.countryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Exercises the real SQL against an in-memory database rather than a mocked DAO. */
@RunWith(RobolectricTestRunner::class)
class CountryDaoTest {

    private lateinit var database: GeoLearnDatabase
    private lateinit var dao: CountryDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            GeoLearnDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.countryDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `round-trips the JSON-backed list columns`() = runTest {
        val france = countryEntity(
            alpha2 = "FR",
            alpha3 = "FRA",
            commonName = "France",
            alternateNames = listOf("French Republic", "La France"),
            capitals = listOf(CapitalPayload("Paris", 48.87, 2.33)),
            borders = listOf("BEL", "DEU", "ESP"),
        )
        dao.upsertAll(listOf(france))

        val stored = requireNotNull(dao.findByAlpha2("FR"))

        assertEquals(listOf("French Republic", "La France"), stored.alternateNames)
        assertEquals(listOf("BEL", "DEU", "ESP"), stored.borders)
        assertEquals("Paris", stored.capitals.single().name)
        assertEquals(48.87, stored.capitals.single().latitude, 0.001)
        assertEquals("EUR", stored.currencies.single().code)
    }

    @Test
    fun `observeAll emits countries sorted by name`() = runTest {
        dao.upsertAll(
            listOf(
                countryEntity("ZW", commonName = "Zimbabwe"),
                countryEntity("AL", commonName = "Albania"),
                countryEntity("MX", commonName = "Mexico"),
            ),
        )

        val names = dao.observeAll().first().map { it.commonName }

        assertEquals(listOf("Albania", "Mexico", "Zimbabwe"), names)
    }

    @Test
    fun `playableCountries excludes records missing a flag, a capital or a population`() =
        runTest {
            dao.upsertAll(
                listOf(
                    countryEntity("DE", commonName = "Germany"),
                    countryEntity("XA", commonName = "No Flag", flagPngUrl = ""),
                    countryEntity("XB", commonName = "No Capital", capitals = emptyList()),
                    countryEntity("XC", commonName = "No People", population = 0),
                ),
            )

            val playable = dao.playableCountries(unMembersOnly = false).map { it.alpha2 }

            assertEquals(listOf("DE"), playable)
        }

    @Test
    fun `playableCountries can narrow to UN members for the harder difficulty`() = runTest {
        dao.upsertAll(
            listOf(
                countryEntity("DE", commonName = "Germany", isUnMember = true),
                countryEntity("XK", commonName = "Kosovo", isUnMember = false),
            ),
        )

        assertEquals(2, dao.playableCountries(unMembersOnly = false).size)
        assertEquals(
            listOf("DE"),
            dao.playableCountries(unMembersOnly = true).map { it.alpha2 },
        )
    }

    @Test
    fun `search matches common, official and alternate names case-insensitively`() = runTest {
        dao.upsertAll(
            listOf(
                countryEntity(
                    alpha2 = "NL",
                    commonName = "Netherlands",
                    officialName = "Kingdom of the Netherlands",
                    alternateNames = listOf("Holland"),
                ),
                countryEntity("DE", commonName = "Germany"),
            ),
        )

        assertEquals(listOf("NL"), dao.search("nether").map { it.alpha2 })
        assertEquals(listOf("NL"), dao.search("KINGDOM").map { it.alpha2 })
        assertEquals(listOf("NL"), dao.search("holland").map { it.alpha2 })
        assertTrue(dao.search("atlantis").isEmpty())
    }

    @Test
    fun `search ranks prefix matches above substring matches`() = runTest {
        dao.upsertAll(
            listOf(
                // "Guinea" appears mid-name here and at the start of the other.
                countryEntity("GQ", alpha3 = "GNQ", commonName = "Equatorial Guinea"),
                countryEntity("GN", alpha3 = "GIN", commonName = "Guinea"),
            ),
        )

        assertEquals(listOf("GN", "GQ"), dao.search("Guinea").map { it.alpha2 })
    }

    @Test
    fun `replaceAll swaps the cache without leaving stale rows behind`() = runTest {
        dao.upsertAll(listOf(countryEntity("AA"), countryEntity("BB")))

        dao.replaceAll(listOf(countryEntity("CC")))

        assertEquals(1, dao.count())
        assertNull(dao.findByAlpha2("AA"))
        assertEquals("CC", requireNotNull(dao.findByAlpha2("CC")).alpha2)
    }

    @Test
    fun `findAllByAlpha3 resolves the border codes a country points at`() = runTest {
        dao.upsertAll(
            listOf(
                countryEntity("FR", alpha3 = "FRA", commonName = "France"),
                countryEntity("DE", alpha3 = "DEU", commonName = "Germany"),
                countryEntity("ES", alpha3 = "ESP", commonName = "Spain"),
            ),
        )

        val neighbours = dao.findAllByAlpha3(listOf("DEU", "ESP")).map { it.commonName }.sorted()

        assertEquals(listOf("Germany", "Spain"), neighbours)
    }

    @Test
    fun `upserting the same country twice updates rather than duplicates it`() = runTest {
        dao.upsertAll(listOf(countryEntity("DE", commonName = "Germany", population = 1)))
        dao.upsertAll(listOf(countryEntity("DE", commonName = "Germany", population = 84_000_000)))

        assertEquals(1, dao.count())
        assertEquals(84_000_000, requireNotNull(dao.findByAlpha2("DE")).population)
    }
}
