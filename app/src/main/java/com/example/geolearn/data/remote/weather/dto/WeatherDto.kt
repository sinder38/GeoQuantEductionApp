package com.example.geolearn.data.remote.weather.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Open-Meteo forecast response */
@Serializable
data class WeatherResponseDto(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "",
    val current: CurrentBlockDto? = null,
    val daily: DailyBlockDto? = null,
)

@Serializable
data class CurrentBlockDto(
    /** Local time at the observation point like `2026-08-06T18:00` */
    val time: String = "",
    @SerialName("temperature_2m") val temperature: Double = 0.0,
    @SerialName("apparent_temperature") val apparentTemperature: Double = 0.0,
    @SerialName("relative_humidity_2m") val humidity: Int = 0,
    val precipitation: Double = 0.0,
    @SerialName("wind_speed_10m") val windSpeed: Double = 0.0,
    @SerialName("weather_code") val weatherCode: Int = -1,
    /** 1 day, 0 night */
    @SerialName("is_day") val isDay: Int = 1,
)

@Serializable
data class DailyBlockDto(
    @SerialName("temperature_2m_max") val maxTemperature: List<Double> = emptyList(),
    @SerialName("temperature_2m_min") val minTemperature: List<Double> = emptyList(),
)
