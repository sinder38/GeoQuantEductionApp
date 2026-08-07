package com.example.geolearn.domain.model

/** A country as the rest of the app understands it */
data class Country(
    /** ISO 3166-1 alpha-2. Primary key everywhere in the app */
    val alpha2: String,
    val alpha3: String,
    val commonName: String,
    val officialName: String,
    /** Aliases */
    val alternateNames: List<String>,
    val capitals: List<Capital>,
    val flagPngUrl: String,
    val flagEmoji: String,
    val region: String,
    val subregion: String,
    val continent: String,
    val areaKm2: Double,
    val population: Long,
    val landlocked: Boolean,
    /** alpha-3 codes of near countries */
    val borders: List<String>,
    val latitude: Double,
    val longitude: Double,
    val currencies: List<Currency>,
    val languages: List<String>,
    val timezones: List<String>,
    val isUnMember: Boolean,
    val isIndependent: Boolean,
) {
    /** The capital weather is sampled from */
    val primaryCapital: Capital? get() = capitals.firstOrNull()

    /** Every string a player could reasonably type for this country */
    val acceptedNames: List<String>
        get() = buildList {
            add(commonName)
            add(officialName)
            addAll(alternateNames)
        }
}

data class Capital(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

data class Currency(
    val code: String,
    val name: String,
    val symbol: String,
)
