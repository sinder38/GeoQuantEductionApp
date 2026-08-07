package com.example.geolearn.data.local.entity

import kotlinx.serialization.Serializable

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
