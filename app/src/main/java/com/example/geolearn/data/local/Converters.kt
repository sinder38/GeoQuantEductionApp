package com.example.geolearn.data.local

import androidx.room.TypeConverter
import com.example.geolearn.data.local.entity.CapitalPayload
import com.example.geolearn.data.local.entity.CurrencyPayload
import com.example.geolearn.data.local.entity.GameMode
import kotlinx.serialization.json.Json

/**
 * Stores the handful of list-valued country columns as JSON text.
 */
class Converters {

    @TypeConverter
    fun stringListToJson(value: List<String>): String = json.encodeToString(value)

    @TypeConverter
    fun jsonToStringList(value: String): List<String> =
        runCatching { json.decodeFromString<List<String>>(value) }.getOrDefault(emptyList())

    @TypeConverter
    fun capitalsToJson(value: List<CapitalPayload>): String = json.encodeToString(value)

    @TypeConverter
    fun jsonToCapitals(value: String): List<CapitalPayload> =
        runCatching { json.decodeFromString<List<CapitalPayload>>(value) }
            .getOrDefault(emptyList())

    @TypeConverter
    fun currenciesToJson(value: List<CurrencyPayload>): String = json.encodeToString(value)

    @TypeConverter
    fun jsonToCurrencies(value: String): List<CurrencyPayload> =
        runCatching { json.decodeFromString<List<CurrencyPayload>>(value) }
            .getOrDefault(emptyList())

    /** Stored by name rather than ordinal so reordering the enum cannot corrupt old rows */
    @TypeConverter
    fun gameModeToString(value: GameMode): String = value.name

    @TypeConverter
    fun stringToGameMode(value: String): GameMode =
        runCatching { GameMode.valueOf(value) }.getOrDefault(GameMode.PRACTICE)

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
