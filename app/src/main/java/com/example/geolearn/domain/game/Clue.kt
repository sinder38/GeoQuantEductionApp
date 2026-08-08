package com.example.geolearn.domain.game

import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.model.Currency
import com.example.geolearn.domain.model.CurrentWeather

/** clue kinds. vaguest first */
enum class ClueKind {
    WEATHER,
    GEOGRAPHY,
    SIZE,
    CULTURE,
    NEIGHBOURS,
    CAPITAL,
    FLAG,
}

sealed interface Clue {

    val kind: ClueKind

    /** Null when Open-Meteo could not be reached */
    data class Weather(val weather: CurrentWeather?) : Clue {
        override val kind: ClueKind get() = ClueKind.WEATHER
    }

    data class Geography(
        val region: String,
        val subregion: String,
        val continent: String,
        val hemisphere: Hemisphere,
    ) : Clue {
        override val kind: ClueKind get() = ClueKind.GEOGRAPHY
    }

    data class Size(val population: Long, val areaKm2: Double) : Clue {
        override val kind: ClueKind get() = ClueKind.SIZE
    }

    data class Culture(val currencies: List<Currency>, val languages: List<String>) : Clue {
        override val kind: ClueKind get() = ClueKind.CULTURE
    }

    data class Neighbours(val names: List<String>, val landlocked: Boolean) : Clue {
        override val kind: ClueKind get() = ClueKind.NEIGHBOURS
    }

    data class CapitalCity(val name: String) : Clue {
        override val kind: ClueKind get() = ClueKind.CAPITAL
    }

    data class Flag(val emoji: String, val pngUrl: String) : Clue {
        override val kind: ClueKind get() = ClueKind.FLAG
    }
}

enum class Hemisphere { NORTHERN, SOUTHERN }

/** *Builds full clue list for a round */
fun buildClues(
    country: Country,
    weather: CurrentWeather?,
    neighbours: List<String>,
): List<Clue> = listOf(
    Clue.Weather(weather),
    Clue.Geography(
        region = country.region,
        subregion = country.subregion,
        continent = country.continent,
        hemisphere = if (country.latitude < 0) Hemisphere.SOUTHERN else Hemisphere.NORTHERN,
    ),
    Clue.Size(population = country.population, areaKm2 = country.areaKm2),
    Clue.Culture(currencies = country.currencies, languages = country.languages),
    Clue.Neighbours(names = neighbours, landlocked = country.landlocked),
    Clue.CapitalCity(name = country.primaryCapital?.name.orEmpty()),
    Clue.Flag(emoji = country.flagEmoji, pngUrl = country.flagPngUrl),
)
