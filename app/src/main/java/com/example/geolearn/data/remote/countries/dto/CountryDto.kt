package com.example.geolearn.data.remote.countries.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * REST Countries wraps every response in {"data": {}} */
@Serializable
data class CountriesEnvelopeDto(
    val data: CountriesPageDto,
)

@Serializable
data class CountriesPageDto(
    val objects: List<CountryDto> = emptyList(),
    val meta: PageMetaDto = PageMetaDto(),
)

@Serializable
data class PageMetaDto(
    val total: Int = 0,
    val count: Int = 0,
    val limit: Int = 0,
    val offset: Int = 0,
    /** True if further pages remain */
    val more: Boolean = false,
)

@Serializable
data class CountryDto(
    val names: NamesDto = NamesDto(),
    val codes: CodesDto = CodesDto(),
    val capitals: List<CapitalDto> = emptyList(),
    val flag: FlagDto = FlagDto(),
    val region: String = "",
    val subregion: String = "",
    val continents: List<String> = emptyList(),
    val area: AreaDto = AreaDto(),
    val population: Long = 0,
    val landlocked: Boolean = false,
    /** alpha-3 codes */
    val borders: List<String> = emptyList(),
    val coordinates: CoordinatesDto = CoordinatesDto(),
    val currencies: List<CurrencyDto> = emptyList(),
    val languages: List<LanguageDto> = emptyList(),
    val timezones: List<String> = emptyList(),
    val classification: ClassificationDto = ClassificationDto(),
)

@Serializable
data class NamesDto(
    val common: String = "",
    val official: String = "",
    val alternates: List<String> = emptyList(),
)

@Serializable
data class CodesDto(
    @SerialName("alpha_2") val alpha2: String = "",
    @SerialName("alpha_3") val alpha3: String = "",
)

@Serializable
data class CapitalDto(
    val name: String = "",
    val coordinates: CoordinatesDto = CoordinatesDto(),
)

@Serializable
data class CoordinatesDto(
    val lat: Double? = null,
    val lng: Double? = null,
)

@Serializable
data class FlagDto(
    @SerialName("url_png") val urlPng: String = "",
    val emoji: String = "",
)

@Serializable
data class AreaDto(
    val kilometers: Double = 0.0,
)

@Serializable
data class CurrencyDto(
    val code: String = "",
    val name: String = "",
    val symbol: String = "",
)

@Serializable
data class LanguageDto(
    val name: String = "",
)

@Serializable
data class ClassificationDto(
    @SerialName("un_member") val unMember: Boolean = false,
    val sovereign: Boolean = false,
    val disputed: Boolean = false,
    @SerialName("iso_status") val isoStatus: String = "",
)
