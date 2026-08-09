package com.example.geolearn.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.geolearn.R
import com.example.geolearn.domain.game.Clue
import com.example.geolearn.domain.game.ClueKind
import com.example.geolearn.domain.game.Hemisphere
import com.example.geolearn.domain.model.CurrentWeather
import com.example.geolearn.domain.model.MeasurementSystem
import java.text.NumberFormat
import kotlin.math.roundToInt

/** One clue, rendered as a card */
@Composable
fun ClueCard(
    clue: Clue,
    units: MeasurementSystem = MeasurementSystem.METRIC,
    modifier: Modifier = Modifier,
) {
    val isLive = clue.kind == ClueKind.WEATHER

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = if (isLive) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        } else {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = clue.kind.icon,
                contentDescription = null,
                modifier = Modifier
                    .size(24.dp)
                    .padding(top = 2.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(clue.kind.titleRes),
                    style = MaterialTheme.typography.labelLarge,
                )
                ClueBody(clue, units)
            }
        }
    }
}

@Composable
private fun ClueBody(clue: Clue, units: MeasurementSystem) {
    when (clue) {
        is Clue.Weather -> WeatherBody(clue.weather, units)

        is Clue.Geography -> {
            ClueHeadline(
                stringResource(
                    R.string.game_clue_geography_body,
                    clue.subregion.ifBlank { clue.region },
                    clue.continent.ifBlank { clue.region },
                ),
            )
            ClueDetail(
                stringResource(
                    when (clue.hemisphere) {
                        Hemisphere.NORTHERN -> R.string.game_hemisphere_northern
                        Hemisphere.SOUTHERN -> R.string.game_hemisphere_southern
                    },
                ),
            )
        }

        is Clue.Size -> ClueHeadline(
            if (clue.areaKm2 > 0) {
                stringResource(
                    if (units == MeasurementSystem.METRIC) {
                        R.string.game_clue_size_body
                    } else {
                        R.string.game_clue_size_body_imperial
                    },
                    clue.population.formatted(),
                    units.area(clue.areaKm2).roundToLong().formatted(),
                )
            } else {
                stringResource(R.string.game_clue_size_population_only, clue.population.formatted())
            },
        )

        is Clue.Culture -> {
            val currencies = clue.currencies.joinToString { "${it.name} (${it.code})" }
            val languages = clue.languages.joinToString()
            if (currencies.isEmpty() && languages.isEmpty()) {
                ClueHeadline(stringResource(R.string.game_clue_culture_unknown))
            } else {
                if (currencies.isNotEmpty()) {
                    ClueHeadline(stringResource(R.string.game_clue_culture_currency, currencies))
                }
                if (languages.isNotEmpty()) {
                    ClueDetail(stringResource(R.string.game_clue_culture_languages, languages))
                }
            }
        }

        is Clue.Neighbours -> {
            ClueHeadline(
                if (clue.names.isEmpty()) {
                    stringResource(R.string.game_clue_neighbours_none)
                } else {
                    stringResource(
                        R.string.game_clue_neighbours_body,
                        clue.names.joinToString(),
                    )
                },
            )
            ClueDetail(
                stringResource(
                    if (clue.landlocked) {
                        R.string.game_clue_neighbours_landlocked
                    } else {
                        R.string.game_clue_neighbours_coastal
                    },
                ),
            )
        }

        is Clue.CapitalCity -> ClueHeadline(
            clue.name.ifBlank { stringResource(R.string.game_clue_capital_unknown) },
        )

        is Clue.Flag -> {
            AsyncImage(
                model = clue.pngUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(72.dp)
                    .padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun WeatherBody(weather: CurrentWeather?, units: MeasurementSystem) {
    if (weather == null) {
        ClueHeadline(stringResource(R.string.game_clue_weather_unavailable))
        return
    }

    ClueHeadline(
        stringResource(
            R.string.game_clue_weather_headline,
            units.degrees(weather.temperatureC),
            weather.condition.label,
        ),
    )
    ClueDetail(
        stringResource(
            R.string.game_clue_weather_detail,
            units.degrees(weather.apparentTemperatureC),
            units.wind(weather.windSpeedKmh),
            weather.humidityPercent,
        ),
    )
    weather.observedAtLocal.timeOfDay()?.let { time ->
        ClueDetail(
            stringResource(R.string.game_clue_weather_local_time, time, weather.timezone),
        )
    }
}

@Composable
private fun ClueHeadline(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun ClueDetail(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall)
}

private val ClueKind.icon: ImageVector
    get() = when (this) {
        ClueKind.WEATHER -> Icons.Outlined.Thermostat
        ClueKind.GEOGRAPHY -> Icons.Outlined.Explore
        ClueKind.SIZE -> Icons.Outlined.Groups
        ClueKind.CULTURE -> Icons.Outlined.Payments
        ClueKind.NEIGHBOURS -> Icons.Outlined.Map
        ClueKind.CAPITAL -> Icons.Outlined.LocationCity
        ClueKind.FLAG -> Icons.Outlined.Flag
    }

private val ClueKind.titleRes: Int
    get() = when (this) {
        ClueKind.WEATHER -> R.string.game_clue_weather_title
        ClueKind.GEOGRAPHY -> R.string.game_clue_geography_title
        ClueKind.SIZE -> R.string.game_clue_size_title
        ClueKind.CULTURE -> R.string.game_clue_culture_title
        ClueKind.NEIGHBOURS -> R.string.game_clue_neighbours_title
        ClueKind.CAPITAL -> R.string.game_clue_capital_title
        ClueKind.FLAG -> R.string.game_clue_flag_title
    }

private fun Long.formatted(): String = NumberFormat.getIntegerInstance().format(this)

private fun Double.roundToLong(): Long = kotlin.math.round(this).toLong()

@Composable
private fun MeasurementSystem.degrees(celsius: Double): String = stringResource(
    if (this == MeasurementSystem.METRIC) R.string.unit_celsius else R.string.unit_fahrenheit,
    temperature(celsius).roundToInt(),
)

@Composable
private fun MeasurementSystem.wind(kmh: Double): String = stringResource(
    if (this == MeasurementSystem.METRIC) R.string.unit_kmh else R.string.unit_mph,
    windSpeed(kmh).roundToInt(),
)

/** Open-Meteo timestamps look like `2026-08-07T14:00, only the clock part is a clue */
private fun String.timeOfDay(): String? =
    substringAfter('T', missingDelimiterValue = "").take(5).takeIf { it.length == 5 }
