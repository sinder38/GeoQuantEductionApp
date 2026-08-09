package com.example.geolearn.data.local.entity

import kotlinx.serialization.Serializable

// Nested JSON stored as TEXT columns via Converters.kt, rather than a normalised child table:
// capitals and currencies are read as a unit and never queried by field.

@Serializable
data class CapitalPayload(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

@Serializable
data class CurrencyPayload(
    val code: String,
    val name: String,
    val symbol: String,
)
