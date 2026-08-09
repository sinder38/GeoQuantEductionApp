package com.example.geolearn

import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.repository.CountryRepository
import com.example.geolearn.domain.repository.WeatherRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

/**
 * End-to-end check of the data layer on a real device.
 *
 * Unlike the JVM tests, which point Retrofit at MockWebServer, this one resolves the whole Hilt
 * graph and talks to the live REST Countries and Open-Meteo APIs. It is the only test that can
 * catch a DI graph that compiles but cannot be constructed, a missing INTERNET permission, or
 * an API key that was never compiled into BuildConfig.
 *
 * It therefore needs a network connection and a configured key, and is excluded from the
 * ordinary JVM test task by living in `androidTest`.
 */
@HiltAndroidTest
class DataLayerIntegrationTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var countryRepository: CountryRepository

    @Inject
    lateinit var weatherRepository: WeatherRepository

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun theApiKeyIsCompiledIn() {
        assertFalse(
            "No REST Countries key in BuildConfig. Set restcountries.apiKey in local.properties.",
            BuildConfig.RESTCOUNTRIES_API_KEY.isBlank(),
        )
    }

    @Test
    fun syncingPopulatesTheCacheFromTheLiveApi() = runBlocking {
        val result = countryRepository.sync(force = true)

        val stored = when (result) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> error("Sync failed: ${result.error}")
        }

        // The dataset holds 254 records; a handful are dropped for missing ISO codes.
        assertTrue("Expected most of the world, got $stored", stored > 200)

        val germany = requireNotNull(countryRepository.getCountry("DE"))
        assertEquals("Germany", germany.commonName)
        assertEquals("Europe", germany.region)
        assertTrue(germany.population > 50_000_000)
        assertEquals("Berlin", germany.primaryCapital?.name)
        assertTrue(germany.borders.contains("FRA"))
    }

    @Test
    fun everyPlayableCountryHasWhatARoundNeeds() = runBlocking {
        countryRepository.sync(force = true)

        val playable = countryRepository.playableCountries(unMembersOnly = false)

        assertTrue("Too few playable countries: ${playable.size}", playable.size > 200)
        playable.forEach { country ->
            assertTrue("${country.commonName} has no flag", country.flagPngUrl.isNotBlank())
            assertNotNull("${country.commonName} has no capital", country.primaryCapital)
            assertTrue("${country.commonName} has no population", country.population > 0)
        }
    }

    @Test
    fun narrowingToUnMembersShrinksThePool() = runBlocking {
        countryRepository.sync(force = true)

        val all = countryRepository.playableCountries(unMembersOnly = false).size
        val unOnly = countryRepository.playableCountries(unMembersOnly = true).size

        assertTrue("Expected fewer UN members ($unOnly) than countries ($all)", unOnly < all)
        assertTrue("Expected around 193 UN members, got $unOnly", unOnly in 180..200)
    }

    @Test
    fun liveWeatherIsAvailableForACapital() = runBlocking {
        countryRepository.sync(force = true)
        val capital = requireNotNull(countryRepository.getCountry("JP")?.primaryCapital)

        val result = weatherRepository.currentWeather(capital.latitude, capital.longitude)

        val weather = when (result) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> error("Weather lookup failed: ${result.error}")
        }
        assertEquals("Asia/Tokyo", weather.timezone)
        assertTrue("Implausible temperature", weather.temperatureC in -60.0..60.0)
        assertTrue("Implausible humidity", weather.humidityPercent in 0..100)
    }

    @Test
    fun weatherForSeveralCapitalsComesBackInOneRequest() = runBlocking {
        countryRepository.sync(force = true)
        val capitals = listOf("JP", "FR", "BR", "ZA")
            .mapNotNull { countryRepository.getCountry(it)?.primaryCapital }

        assertEquals(4, capitals.size)

        val result = weatherRepository.currentWeatherFor(capitals)

        val byName = when (result) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> error("Batched weather lookup failed: ${result.error}")
        }
        assertEquals(capitals.map { it.name }.toSet(), byName.keys)
    }
}
