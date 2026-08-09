package com.example.geolearn.data.repository

import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.data.remote.weather.WeatherApi
import com.example.geolearn.domain.model.Capital
import com.example.geolearn.domain.model.WeatherCondition
import com.example.geolearn.testing.FakeTimeProvider
import com.example.geolearn.testing.loadFixture
import kotlinx.coroutines.Dispatchers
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

class WeatherRepositoryImplTest {

    private lateinit var server: MockWebServer
    private lateinit var api: WeatherApi
    private val time = FakeTimeProvider(nowMillis = 5_000L)

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            explicitNulls = false
        }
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

    private fun repository() = WeatherRepositoryImpl(
        api = api,
        ioDispatcher = Dispatchers.Unconfined,
        timeProvider = time,
    )

    @Test
    fun `fetches and maps current weather`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))

        val result = repository().currentWeather(34.52, 69.18)

        val weather = (result as AppResult.Success).data
        assertEquals(29.4, weather.temperatureC, 0.01)
        assertEquals(WeatherCondition.CLEAR, weather.condition)
        assertEquals("Asia/Kabul", weather.timezone)
    }

    @Test
    fun `a repeat request inside the TTL is served from memory`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))
        val repository = repository()

        repository.currentWeather(34.52, 69.18)
        repository.currentWeather(34.52, 69.18)

        assertEquals(1, server.requestCount)
    }

    @Test
    fun `the cache expires so a clue never goes stale`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))
        val repository = repository()
        repository.currentWeather(34.52, 69.18)

        time.advanceMillis(WeatherRepositoryImpl.CACHE_TTL_MILLIS + 1)
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))
        repository.currentWeather(34.52, 69.18)

        assertEquals(2, server.requestCount)
    }

    @Test
    fun `different coordinates do not share a cache entry`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))
        val repository = repository()

        repository.currentWeather(34.52, 69.18)
        repository.currentWeather(48.86, 2.35)

        assertEquals(2, server.requestCount)
    }

    @Test
    fun `a server error is reported with its status code`() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))

        val result = repository().currentWeather(1.0, 2.0)

        // Only the code is asserted; the reason phrase is whatever the server chose to send.
        val error = (result as AppResult.Failure).error
        assertEquals(503, (error as AppError.Http).code)
    }

    @Test
    fun `several capitals are fetched in one batched request`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_batch.json")))

        val result = repository().currentWeatherFor(
            listOf(
                Capital("Kabul", 34.52, 69.18),
                Capital("Paris", 48.86, 2.35),
                Capital("Canberra", -33.87, 151.2),
            ),
        )

        val byName = (result as AppResult.Success).data
        assertEquals(1, server.requestCount)
        assertEquals(setOf("Kabul", "Paris", "Canberra"), byName.keys)
        // Results are matched positionally: Open-Meteo echoes back its own grid coordinates,
        // not the ones that were requested, so matching on latitude would fail here.
        assertEquals("Asia/Kabul", byName.getValue("Kabul").timezone)
    }

    @Test
    fun `the batch request sends parallel comma-separated coordinate lists`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_batch.json")))

        repository().currentWeatherFor(
            listOf(
                Capital("Kabul", 34.52, 69.18),
                Capital("Paris", 48.86, 2.35),
                Capital("Canberra", -33.87, 151.2),
            ),
        )

        val url = requireNotNull(server.takeRequest().requestUrl)
        assertEquals("34.52,48.86,-33.87", url.queryParameter("latitude"))
        assertEquals("69.18,2.35,151.2", url.queryParameter("longitude"))
    }

    @Test
    fun `a single capital uses the non-batch endpoint, which returns a bare object`() = runTest {
        // Asking Open-Meteo for one coordinate yields an object rather than an array, so the
        // batch method would fail to decode it.
        server.enqueue(MockResponse().setBody(loadFixture("weather_single.json")))

        val result = repository().currentWeatherFor(listOf(Capital("Kabul", 34.52, 69.18)))

        val byName = (result as AppResult.Success).data
        assertEquals(setOf("Kabul"), byName.keys)
        assertEquals(WeatherCondition.CLEAR, byName.getValue("Kabul").condition)
    }

    @Test
    fun `no capitals means no request`() = runTest {
        val result = repository().currentWeatherFor(emptyList())

        assertTrue((result as AppResult.Success).data.isEmpty())
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a batched fetch primes the per-coordinate cache`() = runTest {
        server.enqueue(MockResponse().setBody(loadFixture("weather_batch.json")))
        val repository = repository()
        repository.currentWeatherFor(
            listOf(
                Capital("Kabul", 34.52, 69.18),
                Capital("Paris", 48.86, 2.35),
                Capital("Canberra", -33.87, 151.2),
            ),
        )

        repository.currentWeather(48.86, 2.35)

        assertEquals(1, server.requestCount)
    }
}
