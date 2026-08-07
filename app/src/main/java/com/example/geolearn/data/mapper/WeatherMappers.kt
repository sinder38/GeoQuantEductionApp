package com.example.geolearn.data.mapper

import com.example.geolearn.data.remote.weather.dto.WeatherResponseDto
import com.example.geolearn.domain.model.CurrentWeather
import com.example.geolearn.domain.model.WeatherCondition

/** Converts an Open-Meteo response into a CurrentWeather, or null when unusable */
fun WeatherResponseDto.toDomainOrNull(): CurrentWeather? {
    val current = current ?: return null
    return CurrentWeather(
        temperatureC = current.temperature,
        apparentTemperatureC = current.apparentTemperature,
        humidityPercent = current.humidity,
        precipitationMm = current.precipitation,
        windSpeedKmh = current.windSpeed,
        condition = WeatherCondition.fromWmoCode(current.weatherCode),
        isDay = current.isDay == 1,
        observedAtLocal = current.time,
        timezone = timezone,
        dailyMinC = daily?.minTemperature?.firstOrNull(),
        dailyMaxC = daily?.maxTemperature?.firstOrNull(),
    )
}
