package com.example.geolearn.data.repository

import com.example.geolearn.core.di.IoDispatcher
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.core.time.TimeProvider
import com.example.geolearn.data.local.dao.CountryDao
import com.example.geolearn.data.local.entity.CountryEntity
import com.example.geolearn.data.local.preferences.UserPreferencesDataSource
import com.example.geolearn.data.mapper.toDomain
import com.example.geolearn.data.mapper.toEntityOrNull
import com.example.geolearn.data.remote.apiCall
import com.example.geolearn.data.remote.countries.CountriesApi
import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.repository.CountryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.time.Duration.Companion.days

/** country data */
@Singleton
class CountryRepositoryImpl @Inject constructor(
    private val api: CountriesApi,
    private val countryDao: CountryDao,
    private val preferences: UserPreferencesDataSource,
    @param:Named(REST_COUNTRIES_API_KEY) private val apiKey: String,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val timeProvider: TimeProvider,
) : CountryRepository {

    override fun observeCountries(): Flow<List<Country>> =
        countryDao.observeAll().map { entities -> entities.toDomain() }

    override suspend fun getCountry(alpha2: String): Country? = withContext(ioDispatcher) {
        countryDao.findByAlpha2(alpha2.uppercase())?.toDomain()
    }

    override suspend fun getCountriesByAlpha3(alpha3Codes: List<String>): List<Country> =
        withContext(ioDispatcher) {
            if (alpha3Codes.isEmpty()) {
                emptyList()
            } else {
                countryDao.findAllByAlpha3(alpha3Codes.map { it.uppercase() }).toDomain()
            }
        }

    override suspend fun playableCountries(unMembersOnly: Boolean): List<Country> =
        withContext(ioDispatcher) {
            countryDao.playableCountries(unMembersOnly).toDomain()
        }

    override suspend fun search(query: String, limit: Int): List<Country> =
        withContext(ioDispatcher) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) emptyList() else countryDao.search(trimmed, limit).toDomain()
        }

    override suspend fun needsSync(): Boolean = withContext(ioDispatcher) {
        if (countryDao.count() == 0) return@withContext true
        val lastSync = preferences.lastCountrySyncAtOnce()
        timeProvider.nowMillis() - lastSync > CACHE_TTL_MILLIS
    }

    override suspend fun sync(force: Boolean): AppResult<Int> = withContext(ioDispatcher) {
        // Fail fast
        if (apiKey.isBlank()) return@withContext AppResult.Failure(AppError.MissingApiKey)
        if (!force && !needsSync()) return@withContext AppResult.Success(countryDao.count())

        when (val result = apiCall { fetchAllPages() }) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val entities = result.data
                if (entities.isEmpty()) {
                    // Never wipe ache because of an empty response
                    AppResult.Failure(AppError.NoCachedData)
                } else {
                    countryDao.replaceAll(entities)
                    preferences.setLastCountrySyncAt(timeProvider.nowMillis())
                    AppResult.Success(entities.size)
                }
            }
        }
    }

    /** Walks paginated endpoint until the server stops giving more results */
    private suspend fun fetchAllPages(): List<CountryEntity> {
        val collected = mutableListOf<CountryEntity>()
        var offset = 0
        var page = 0

        while (page < MAX_PAGES) {
            val envelope = api.listCountries(
                limit = CountriesApi.MAX_PAGE_SIZE,
                offset = offset,
            )
            collected += envelope.data.objects.mapNotNull { it.toEntityOrNull() }

            val meta = envelope.data.meta
            if (!meta.more || envelope.data.objects.isEmpty()) break
            offset += CountriesApi.MAX_PAGE_SIZE
            page++
        }

        return collected.distinctBy { it.alpha2 }
    }

    companion object {
        const val REST_COUNTRIES_API_KEY = "restCountriesApiKey"

        /** Country facts update rarely; a weekly refresh should be enough */
        val CACHE_TTL_MILLIS = 7.days.inWholeMilliseconds

        private const val MAX_PAGES = 20
    }
}
