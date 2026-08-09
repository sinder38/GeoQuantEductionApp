package com.example.geolearn.testing

import com.example.geolearn.data.local.entity.CapitalPayload
import com.example.geolearn.data.local.entity.CountryEntity
import com.example.geolearn.data.local.entity.CurrencyPayload
import com.example.geolearn.data.local.entity.GuessEntity
import com.example.geolearn.data.local.projection.ExploredCountry
import com.example.geolearn.data.mapper.toDomain
import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.model.GameMode

/** Builders that keep the tests focused on the field under test. */
fun countryEntity(
    alpha2: String,
    alpha3: String = alpha2 + "X",
    commonName: String = alpha2,
    officialName: String = "Republic of $commonName",
    alternateNames: List<String> = emptyList(),
    capitals: List<CapitalPayload> = listOf(CapitalPayload("Capital of $commonName", 1.0, 2.0)),
    flagPngUrl: String = "https://flags.example/$alpha2.png",
    flagEmoji: String = "🏳",
    region: String = "Europe",
    subregion: String = "Western Europe",
    population: Long = 1_000_000,
    landlocked: Boolean = false,
    borders: List<String> = emptyList(),
    isUnMember: Boolean = true,
    latitude: Double = 1.0,
    areaKm2: Double = 1000.0,
    currencies: List<CurrencyPayload> = listOf(CurrencyPayload("EUR", "Euro", "€")),
    languages: List<String> = listOf("English"),
): CountryEntity = CountryEntity(
    alpha2 = alpha2,
    alpha3 = alpha3,
    commonName = commonName,
    officialName = officialName,
    alternateNames = alternateNames,
    capitals = capitals,
    flagPngUrl = flagPngUrl,
    flagEmoji = flagEmoji,
    region = region,
    subregion = subregion,
    continent = region,
    areaKm2 = areaKm2,
    population = population,
    landlocked = landlocked,
    borders = borders,
    latitude = latitude,
    longitude = 2.0,
    currencies = currencies,
    languages = languages,
    timezones = listOf("UTC+01:00"),
    isUnMember = isUnMember,
    isIndependent = true,
)

/** The same builder, one layer up. Most game logic works in domain terms rather than rows */
fun country(
    alpha2: String,
    commonName: String = alpha2,
    officialName: String = "Republic of $commonName",
    alternateNames: List<String> = emptyList(),
    capitals: List<CapitalPayload> = listOf(CapitalPayload("Capital of $commonName", 1.0, 2.0)),
    region: String = "Europe",
    population: Long = 1_000_000,
    landlocked: Boolean = false,
    borders: List<String> = emptyList(),
    isUnMember: Boolean = true,
    latitude: Double = 1.0,
    areaKm2: Double = 1000.0,
    currencies: List<CurrencyPayload> = listOf(CurrencyPayload("EUR", "Euro", "€")),
    languages: List<String> = listOf("English"),
): Country = countryEntity(
    alpha2 = alpha2,
    commonName = commonName,
    officialName = officialName,
    alternateNames = alternateNames,
    capitals = capitals,
    region = region,
    population = population,
    landlocked = landlocked,
    borders = borders,
    isUnMember = isUnMember,
    latitude = latitude,
    areaKm2 = areaKm2,
    currencies = currencies,
    languages = languages,
).toDomain()

fun exploredCountry(
    alpha2: String,
    commonName: String = alpha2,
    region: String = "Europe",
    flagEmoji: String = "🏳",
    timesSeen: Int = 1,
    timesCorrect: Int = 1,
    lastPlayedAt: Long = 0L,
): ExploredCountry = ExploredCountry(
    alpha2 = alpha2,
    commonName = commonName,
    region = region,
    flagEmoji = flagEmoji,
    timesSeen = timesSeen,
    timesCorrect = timesCorrect,
    lastPlayedAt = lastPlayedAt,
)

fun guessEntity(
    targetAlpha2: String,
    correct: Boolean,
    region: String = "Europe",
    playedAt: Long = 0L,
    mode: GameMode = GameMode.DAILY,
    cluesRevealed: Int = 1,
    score: Int = if (correct) 100 else 0,
    guessedAlpha2: String? = if (correct) targetAlpha2 else "ZZ",
): GuessEntity = GuessEntity(
    targetAlpha2 = targetAlpha2,
    guessedAlpha2 = guessedAlpha2,
    correct = correct,
    region = region,
    mode = mode,
    cluesRevealed = cluesRevealed,
    score = score,
    playedAt = playedAt,
)
