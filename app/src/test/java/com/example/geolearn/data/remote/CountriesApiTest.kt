package com.example.geolearn.data.remote

import com.example.geolearn.data.remote.countries.CountriesApi
import com.example.geolearn.testing.loadFixture
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Decodes captured REST Countries v5 responses through the real Retrofit stack, so the DTOs
 * are checked against payloads the live API actually produced.
 */
class CountriesApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: CountriesApi

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CountriesApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `decodes a real page into DTOs`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("countries_page1.json")))

        val page = api.listCountries().data

        assertEquals(3, page.objects.size)
        assertEquals(254, page.meta.total)
        assertTrue("expected more pages", page.meta.more)

        val germany = page.objects.first { it.codes.alpha2 == "DE" }
        assertEquals("Germany", germany.names.common)
        assertEquals("Federal Republic of Germany", germany.names.official)
        assertEquals("DEU", germany.codes.alpha3)
        assertEquals("Europe", germany.region)
        assertEquals("Western Europe", germany.subregion)
        assertEquals(9, germany.borders.size)
        assertTrue(germany.classification.unMember)
    }

    @Test
    fun `reads capital coordinates, which is what the weather clue depends on`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("countries_page1.json")))

        val germany = api.listCountries().data.objects.first { it.codes.alpha2 == "DE" }
        val berlin = germany.capitals.single()

        assertEquals("Berlin", berlin.name)
        assertEquals(52.52, requireNotNull(berlin.coordinates.lat), 0.01)
        assertEquals(13.4, requireNotNull(berlin.coordinates.lng), 0.01)
    }

    @Test
    fun `sends the pagination and field-selection query parameters`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("countries_page1.json")))

        api.listCountries(limit = 100, offset = 200)

        val request = server.takeRequest()
        val url = requireNotNull(request.requestUrl)
        assertEquals("/countries/v5", url.encodedPath)
        assertEquals("100", url.queryParameter("limit"))
        assertEquals("200", url.queryParameter("offset"))
        // Without the allowlist each record carries 26 name translations.
        assertEquals(CountriesApi.DEFAULT_FIELDS, url.queryParameter("response_fields"))
    }

    @Test
    fun `tolerates a payload carrying fields the DTOs do not declare`() = runTest {
        // The DTOs opt into ignoreUnknownKeys precisely so the API can keep adding fields.
        server.enqueue(
            MockResponse().setBody(
                """
                {"data":{"objects":[{"names":{"common":"Testland"},
                "codes":{"alpha_2":"TL","alpha_3":"TLD"},
                "brand_new_field":{"nested":true}}],
                "meta":{"total":1,"more":false,"surprise":"hello"}}}
                """.trimIndent(),
            ),
        )

        val page = api.listCountries().data

        assertEquals("Testland", page.objects.single().names.common)
        assertEquals(1, page.meta.total)
    }
}
