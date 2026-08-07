package com.example.geolearn.domain.repository

import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.model.Capital
import com.example.geolearn.domain.model.CurrentWeather

/** * Live weather at capital cities*/
interface WeatherRepository {

    suspend fun currentWeather(latitude: Double, longitude: Double): AppResult<CurrentWeather>

    suspend fun currentWeatherFor(capitals: List<Capital>): AppResult<Map<String, CurrentWeather>>
}
