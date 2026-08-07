package com.example.geolearn.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Cached country reference data */
@Entity(tableName = "countries")
data class CountryEntity(
    @PrimaryKey
    @ColumnInfo(name = "alpha2") val alpha2: String,
    @ColumnInfo(name = "alpha3") val alpha3: String,
    @ColumnInfo(name = "common_name") val commonName: String,
    @ColumnInfo(name = "official_name") val officialName: String,
    @ColumnInfo(name = "alternate_names") val alternateNames: List<String>,
    @ColumnInfo(name = "capitals") val capitals: List<CapitalPayload>,
    @ColumnInfo(name = "flag_png_url") val flagPngUrl: String,
    @ColumnInfo(name = "flag_emoji") val flagEmoji: String,
    @ColumnInfo(name = "region") val region: String,
    @ColumnInfo(name = "subregion") val subregion: String,
    @ColumnInfo(name = "continent") val continent: String,
    @ColumnInfo(name = "area_km2") val areaKm2: Double,
    @ColumnInfo(name = "population") val population: Long,
    @ColumnInfo(name = "landlocked") val landlocked: Boolean,
    @ColumnInfo(name = "borders") val borders: List<String>,
    @ColumnInfo(name = "latitude") val latitude: Double,
    @ColumnInfo(name = "longitude") val longitude: Double,
    @ColumnInfo(name = "currencies") val currencies: List<CurrencyPayload>,
    @ColumnInfo(name = "languages") val languages: List<String>,
    @ColumnInfo(name = "timezones") val timezones: List<String>,
    @ColumnInfo(name = "un_member") val isUnMember: Boolean,
    @ColumnInfo(name = "independent") val isIndependent: Boolean,
)
