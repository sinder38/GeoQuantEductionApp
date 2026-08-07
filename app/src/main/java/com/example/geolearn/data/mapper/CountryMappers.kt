package com.example.geolearn.data.mapper

import com.example.geolearn.data.local.entity.CapitalPayload
import com.example.geolearn.data.local.entity.CountryEntity
import com.example.geolearn.data.local.entity.CurrencyPayload
import com.example.geolearn.data.remote.countries.dto.CountryDto
import com.example.geolearn.domain.model.Capital
import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.model.Currency

/**
 * Converts a RESTCountries record into app row, or returns null if the record in unusable*/
fun CountryDto.toEntityOrNull(): CountryEntity? {
    val alpha2 = codes.alpha2.trim().uppercase()
    val alpha3 = codes.alpha3.trim().uppercase()
    if (alpha2.isEmpty() || alpha3.isEmpty()) return null
    if (names.common.isBlank()) return null

    val capitals = capitals.mapNotNull { capital ->
        val lat = capital.coordinates.lat
        val lng = capital.coordinates.lng
        if (capital.name.isBlank() || lat == null || lng == null) {
            null
        } else {
            CapitalPayload(name = capital.name, latitude = lat, longitude = lng)
        }
    }

    return CountryEntity(
        alpha2 = alpha2,
        alpha3 = alpha3,
        commonName = names.common,
        officialName = names.official.ifBlank { names.common },
        alternateNames = names.alternates.filter { it.isNotBlank() },
        capitals = capitals,
        flagPngUrl = flag.urlPng,
        flagEmoji = flag.emoji,
        region = region,
        subregion = subregion,
        continent = continents.firstOrNull().orEmpty().ifBlank { region },
        areaKm2 = area.kilometers,
        population = population,
        landlocked = landlocked,
        borders = borders.map { it.trim().uppercase() }.filter { it.isNotEmpty() },
        latitude = coordinates.lat ?: 0.0,
        longitude = coordinates.lng ?: 0.0,
        currencies = currencies
            .filter { it.code.isNotBlank() }
            .map { CurrencyPayload(code = it.code, name = it.name, symbol = it.symbol) },
        languages = languages.map { it.name }.filter { it.isNotBlank() }.distinct(),
        timezones = timezones.filter { it.isNotBlank() },
        isUnMember = classification.unMember,
        isIndependent = classification.sovereign,
    )
}

fun CountryEntity.toDomain(): Country = Country(
    alpha2 = alpha2,
    alpha3 = alpha3,
    commonName = commonName,
    officialName = officialName,
    alternateNames = alternateNames,
    capitals = capitals.map { Capital(it.name, it.latitude, it.longitude) },
    flagPngUrl = flagPngUrl,
    flagEmoji = flagEmoji,
    region = region,
    subregion = subregion,
    continent = continent,
    areaKm2 = areaKm2,
    population = population,
    landlocked = landlocked,
    borders = borders,
    latitude = latitude,
    longitude = longitude,
    currencies = currencies.map { Currency(it.code, it.name, it.symbol) },
    languages = languages,
    timezones = timezones,
    isUnMember = isUnMember,
    isIndependent = isIndependent,
)

fun List<CountryEntity>.toDomain(): List<Country> = map { it.toDomain() }
