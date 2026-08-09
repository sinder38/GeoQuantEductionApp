package com.example.geolearn.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.data.local.GeoLearnDatabase
import com.example.geolearn.data.local.preferences.UserPreferencesDataSource
import com.example.geolearn.data.remote.countries.CountriesApi
import com.example.geolearn.testing.FakeTimeProvider
import com.example.geolearn.testing.loadFixture
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Drives the repository through a real Room database and a real HTTP stack pointed at
 * MockWebServer, so pagination, the cache swap and the failure paths are all genuinely
 * exercised rather than stubbed.
 */
@RunWith(RobolectricTestRunner::class)
class CountryRepositoryImplTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var database: GeoLearnDatabase
    private lateinit var api: CountriesApi
    private lateinit var preferences: UserPreferencesDataSource
    private val time = FakeTimeProvider(nowMillis = 1_000_000L)

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            GeoLearnDatabase::class.java,
        ).allowMainThreadQueries().build()

        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CountriesApi::class.java)

        preferences = UserPreferencesDataSource(
            PreferenceDataStoreFactory.create {
                temporaryFolder.newFile("test.preferences_pb")
            },
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
        database.close()
    }

    private fun repository(apiKey: String = "test-key") = CountryRepositoryImpl(
        api = api,
        countryDao = database.countryDao(),
        preferences = preferences,
        apiKey = apiKey,
        ioDispatcher = Dispatchers.Unconfined,
        timeProvider = time,
    )

    private fun enqueueBothPages() {
        server.enqueue(MockResponse().setBody(loadFixture("countries_page1.json")))
        server.enqueue(MockResponse().setBody(loadFixture("countries_page2.json")))
    }

    @Test
    fun `sync follows pagination until the server stops reporting more`() = runTest {
        enqueueBothPages()

        val result = repository().sync()

        // Five records across the two pages, minus Abkhazia which has no ISO code.
        assertEquals(AppResult.Success(4), result)
        assertEquals(2, server.requestCount)
        assertEquals("0", server.takeRequest().requestUrl?.queryParameter("offset"))
        assertEquals("100", server.takeRequest().requestUrl?.queryParameter("offset"))
    }

    @Test
    fun `synced countries become observable from the cache`() = runTest {
        enqueueBothPages()

        repository().sync()

        val names = database.countryDao().observeAll().first().map { it.commonName }
        assertEquals(listOf("Bolivia", "Germany", "Japan", "South Africa"), names)
    }

    @Test
    fun `sync sends the bearer token when one is configured`() = runTest {
        enqueueBothPages()

        CountryRepositoryImpl(
            api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(
                    OkHttpClient.Builder()
                        .addInterceptor(
                            com.example.geolearn.data.remote.ApiKeyInterceptor { "secret-key" },
                        )
                        .build(),
                )
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(CountriesApi::class.java),
            countryDao = database.countryDao(),
            preferences = preferences,
            apiKey = "secret-key",
            ioDispatcher = Dispatchers.Unconfined,
            timeProvider = time,
        ).sync()

        assertEquals("Bearer secret-key", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `a blank key fails fast instead of letting the server answer 401`() = runTest {
        val result = repository(apiKey = "").sync()

        assertEquals(AppResult.Failure(AppError.MissingApiKey), result)
        // Nothing should have gone out over the wire.
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a server error leaves the existing cache intact`() = runTest {
        enqueueBothPages()
        val repository = repository()
        repository.sync()
        assertEquals(4, database.countryDao().count())

        server.enqueue(MockResponse().setResponseCode(500))
        val result = repository.sync(force = true)

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.Http(500, "Server Error"), (result as AppResult.Failure).error)
        assertEquals(4, database.countryDao().count())
    }

    @Test
    fun `an empty response does not wipe a working cache`() = runTest {
        enqueueBothPages()
        val repository = repository()
        repository.sync()

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"objects":[],"meta":{"total":0,"more":false}}}""",
            ),
        )
        val result = repository.sync(force = true)

        assertEquals(AppResult.Failure(AppError.NoCachedData), result)
        assertEquals(4, database.countryDao().count())
    }

    @Test
    fun `sync is skipped while the cache is fresh, and runs again once it expires`() = runTest {
        enqueueBothPages()
        val repository = repository()
        repository.sync()
        assertEquals(2, server.requestCount)

        // Still inside the seven-day window.
        assertFalse(repository.needsSync())
        repository.sync()
        assertEquals(2, server.requestCount)

        time.advanceMillis(CountryRepositoryImpl.CACHE_TTL_MILLIS + 1)
        assertTrue(repository.needsSync())
        enqueueBothPages()
        repository.sync()
        assertEquals(4, server.requestCount)
    }

    @Test
    fun `force re-syncs even when the cache is fresh`() = runTest {
        enqueueBothPages()
        val repository = repository()
        repository.sync()

        enqueueBothPages()
        repository.sync(force = true)

        assertEquals(4, server.requestCount)
    }

    @Test
    fun `an empty cache always needs a sync regardless of the last sync time`() = runTest {
        enqueueBothPages()
        val repository = repository()
        repository.sync()

        database.countryDao().deleteAll()

        assertTrue(repository.needsSync())
    }

    @Test
    fun `lookups are case-insensitive on the ISO code`() = runTest {
        enqueueBothPages()
        val repository = repository()
        repository.sync()

        assertEquals("Germany", repository.getCountry("de")?.commonName)
        assertEquals("Germany", repository.getCountry("DE")?.commonName)
        assertNull(repository.getCountry("ZZ"))
    }

    @Test
    fun `search returns nothing for a blank query rather than the whole world`() = runTest {
        enqueueBothPages()
        val repository = repository()
        repository.sync()

        assertTrue(repository.search("   ").isEmpty())
        assertEquals(listOf("Germany"), repository.search("germ").map { it.commonName })
    }

    @Test
    fun `border codes resolve to the countries they name`() = runTest {
        enqueueBothPages()
        val repository = repository()
        repository.sync()

        val germany = requireNotNull(repository.getCountry("DE"))
        val neighbours = repository.getCountriesByAlpha3(germany.borders)

        // Only the neighbours that are themselves in the fixture can resolve.
        assertTrue(germany.borders.contains("FRA"))
        assertTrue(neighbours.all { it.alpha3 in germany.borders })
    }

    @Test
    fun `resolving an empty border list does not hit the database`() = runTest {
        assertEquals(emptyList<Any>(), repository().getCountriesByAlpha3(emptyList()))
    }

    private companion object {
        /** Configured the same way NetworkModule does, and shared for the same reason */
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            explicitNulls = false
        }
    }
}
