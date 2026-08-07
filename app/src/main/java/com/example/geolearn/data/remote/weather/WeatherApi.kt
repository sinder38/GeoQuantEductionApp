package com.example.geolearn.data.remote.weather

import com.example.geolearn.data.remote.weather.dto.WeatherResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/** Open-Meteo forecast API*/
interface WeatherApi {

    @GET("v1/forecast")
    suspend fun currentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = CURRENT_FIELDS,
        @Query("daily") daily: String = DAILY_FIELDS,
        @Query("forecast_days") forecastDays: Int = 1,
        @Query("timezone") timezone: String = "auto",
    ): WeatherResponseDto

    /** Current conditions at several points in one request */
    @GET("v1/forecast")
    suspend fun currentWeatherBatch(
        @Query("latitude") latitudes: String,
        @Query("longitude") longitudes: String,
        @Query("current") current: String = CURRENT_FIELDS,
        @Query("daily") daily: String = DAILY_FIELDS,
        @Query("forecast_days") forecastDays: Int = 1,
        @Query("timezone") timezone: String = "auto",
    ): List<WeatherResponseDto>

    companion object {
        const val BASE_URL = "https://api.open-meteo.com/"

        const val CURRENT_FIELDS =
            "temperature_2m,relative_humidity_2m,apparent_temperature,is_day," +
                "precipitation,weather_code,wind_speed_10m"

        const val DAILY_FIELDS = "temperature_2m_max,temperature_2m_min"
    }
}
