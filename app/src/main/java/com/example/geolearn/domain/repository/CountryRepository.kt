package com.example.geolearn.domain.repository

import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.model.Country
import kotlinx.coroutines.flow.Flow

/** Country reference data, served from the local cache and topped up from REST Countries */
interface CountryRepository {

    fun observeCountries(): Flow<List<Country>>

    suspend fun getCountry(alpha2: String): Country?

    suspend fun getCountriesByAlpha3(alpha3Codes: List<String>): List<Country>

    /** Countries eligible to be a mystery target */
    suspend fun playableCountries(unMembersOnly: Boolean): List<Country>

    suspend fun search(query: String, limit: Int = 20): List<Country>

    /** True when the cache is empty or older than the refresh window */
    suspend fun needsSync(): Boolean

    suspend fun sync(force: Boolean = false): AppResult<Int>
}
