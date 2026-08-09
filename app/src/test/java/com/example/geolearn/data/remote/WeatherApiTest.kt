package com.example.geolearn.data.remote

import com.example.geolearn.data.mapper.toDomainOrNull
import com.example.geolearn.data.remote.weather.WeatherApi
import com.example.geolearn.domain.model.WeatherCondition
import com.example.geolearn.testing.loadFixture
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class WeatherApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: WeatherApi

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
            .create(WeatherApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `decodes a single-coordinate response`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))

        val response = api.currentWeather(latitude = 34.52, longitude = 69.18)
        val current = requireNotNull(response.current)

        assertEquals("Asia/Kabul", response.timezone)
        assertEquals(29.4, current.temperature, 0.01)
        assertEquals(26.2, current.apparentTemperature, 0.01)
        assertEquals(19, current.humidity)
        assertEquals(10.3, current.windSpeed, 0.01)
        assertEquals(0, current.weatherCode)
        assertEquals(1, current.isDay)
    }

    @Test
    fun `decodes a multi-coordinate response, which comes back as an array`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_batch.json")))

        val responses = api.currentWeatherBatch(
            latitudes = "34.52,48.86,-33.87",
            longitudes = "69.18,2.35,151.2",
        )

        assertEquals(3, responses.size)
        assertEquals("Asia/Kabul", responses[0].timezone)
        responses.forEach { assertNotNull(it.current) }
    }

    @Test
    fun `sends coordinates and the requested measurement fields`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))

        api.currentWeather(latitude = 52.52, longitude = 13.41)

        val url = requireNotNull(server.takeRequest().requestUrl)
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("52.52", url.queryParameter("latitude"))
        assertEquals("13.41", url.queryParameter("longitude"))
        assertEquals("auto", url.queryParameter("timezone"))
        assertTrue(
            requireNotNull(url.queryParameter("current")).contains("temperature_2m"),
        )
    }

    @Test
    fun `maps a decoded response onto the domain model`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))

        val weather = requireNotNull(api.currentWeather(34.52, 69.18).toDomainOrNull())

        assertEquals(WeatherCondition.CLEAR, weather.condition)
        assertTrue(weather.isDay)
        assertEquals("Asia/Kabul", weather.timezone)
        assertEquals(33.1, requireNotNull(weather.dailyMaxC), 0.01)
        assertEquals(17.3, requireNotNull(weather.dailyMinC), 0.01)
    }

    @Test
    fun `a response with no current block maps to null instead of a bogus observation`() =
        runTest {
            server.enqueue(MockResponse().setBody("""{"latitude":0.0,"longitude":0.0}"""))

            assertNull(api.currentWeather(0.0, 0.0).toDomainOrNull())
        }
}
