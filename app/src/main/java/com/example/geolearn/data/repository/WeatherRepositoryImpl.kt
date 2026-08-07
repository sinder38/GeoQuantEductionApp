package com.example.geolearn.data.repository

import com.example.geolearn.core.di.IoDispatcher
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.core.time.TimeProvider
import com.example.geolearn.data.mapper.toDomainOrNull
import com.example.geolearn.data.remote.apiCall
import com.example.geolearn.data.remote.weather.WeatherApi
import com.example.geolearn.domain.model.Capital
import com.example.geolearn.domain.model.CurrentWeather
import com.example.geolearn.domain.repository.WeatherRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes

/** Live capital-city weather */
@Singleton
class WeatherRepositoryImpl @Inject constructor(
    private val api: WeatherApi,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val timeProvider: TimeProvider,
) : WeatherRepository {

    private data class CacheEntry(val weather: CurrentWeather, val fetchedAt: Long)

    private val mutex = Mutex()
    private val cache = mutableMapOf<String, CacheEntry>()

    override suspend fun currentWeather(
        latitude: Double,
        longitude: Double,
    ): AppResult<CurrentWeather> = withContext(ioDispatcher) {
        cached(cacheKey(latitude, longitude))?.let { return@withContext AppResult.Success(it) }

        when (val result = apiCall { api.currentWeather(latitude, longitude) }) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val weather = result.data.toDomainOrNull()
                    ?: return@withContext AppResult.Failure(
                        AppError.Serialization(IllegalStateException("No current block")),
                    )
                store(cacheKey(latitude, longitude), weather)
                AppResult.Success(weather)
            }
        }
    }

    override suspend fun currentWeatherFor(
        capitals: List<Capital>,
    ): AppResult<Map<String, CurrentWeather>> = withContext(ioDispatcher) {
        if (capitals.isEmpty()) return@withContext AppResult.Success(emptyMap())

        // Open-Meteo returns a bare object for one coordinate and an array for several, so a
        // single capital has to go through the non-batch endpoint.
        if (capitals.size == 1) {
            val capital = capitals.first()
            return@withContext when (
                val single = currentWeather(capital.latitude, capital.longitude)
            ) {
                is AppResult.Failure -> single
                is AppResult.Success -> AppResult.Success(mapOf(capital.name to single.data))
            }
        }

        val result = apiCall {
            api.currentWeatherBatch(
                latitudes = capitals.joinToString(",") { it.latitude.toString() },
                longitudes = capitals.joinToString(",") { it.longitude.toString() },
            )
        }

        when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                // Responses come back positionally, so zip rather than match on coordinates:
                // Open-Meteo snaps each request to its nearest grid point and echoes that back,
                // not the latitude and longitude that were sent.
                val byCapital = capitals.zip(result.data)
                    .mapNotNull { (capital, dto) ->
                        dto.toDomainOrNull()?.let { weather ->
                            store(cacheKey(capital.latitude, capital.longitude), weather)
                            capital.name to weather
                        }
                    }
                    .toMap()
                AppResult.Success(byCapital)
            }
        }
    }

    private suspend fun cached(key: String): CurrentWeather? = mutex.withLock {
        val entry = cache[key] ?: return null
        if (timeProvider.nowMillis() - entry.fetchedAt > CACHE_TTL_MILLIS) {
            cache.remove(key)
            null
        } else {
            entry.weather
        }
    }

    private suspend fun store(key: String, weather: CurrentWeather) = mutex.withLock {
        cache[key] = CacheEntry(weather, timeProvider.nowMillis())
    }

    /**
     * Rounded so that trivially different coordinates for one city share a cache slot.
     * Formatted against [Locale.ROOT]; the device locale would render the decimal point as a
     * comma in much of Europe and collide with the separator.
     */
    private fun cacheKey(latitude: Double, longitude: Double): String =
        String.format(Locale.ROOT, "%.2f,%.2f", latitude, longitude)

    companion object {
        val CACHE_TTL_MILLIS = 15.minutes.inWholeMilliseconds
    }
}
