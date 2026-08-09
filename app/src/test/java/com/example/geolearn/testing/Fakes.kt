package com.example.geolearn.testing

import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.data.local.projection.ExploredCountry
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.data.local.projection.RegionAccuracy
import com.example.geolearn.domain.game.Round
import com.example.geolearn.domain.model.Capital
import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.model.CurrentWeather
import com.example.geolearn.domain.model.Difficulty
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.domain.model.Streaks
import com.example.geolearn.domain.model.ThemeMode
import com.example.geolearn.domain.model.UserPreferences
import com.example.geolearn.domain.model.WeatherCondition
import com.example.geolearn.domain.repository.CountryRepository
import com.example.geolearn.domain.repository.GameRepository
import com.example.geolearn.domain.repository.PreferencesRepository
import com.example.geolearn.domain.repository.StatsRepository
import com.example.geolearn.domain.repository.WeatherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

val sampleWeather = CurrentWeather(
    temperatureC = 21.4,
    apparentTemperatureC = 20.1,
    humidityPercent = 62,
    precipitationMm = 0.0,
    windSpeedKmh = 9.3,
    condition = WeatherCondition.CLEAR,
    isDay = true,
    observedAtLocal = "2026-08-07T15:00",
    timezone = "Europe/Lisbon",
    dailyMinC = 15.0,
    dailyMaxC = 26.0,
)

/** An atlas held in memory, with the same filtering rules the SQL version applies */
class FakeCountryRepository(countries: List<Country> = emptyList()) : CountryRepository {

    private val state = MutableStateFlow(countries)

    var syncResult: AppResult<Int> = AppResult.Success(0)
    var syncCount = 0
        private set

    fun setCountries(countries: List<Country>) {
        state.value = countries
    }

    override fun observeCountries(): Flow<List<Country>> = state

    override suspend fun getCountry(alpha2: String): Country? =
        state.value.firstOrNull { it.alpha2.equals(alpha2, ignoreCase = true) }

    override suspend fun getCountriesByAlpha3(alpha3Codes: List<String>): List<Country> {
        val wanted = alpha3Codes.map { it.uppercase() }.toSet()
        return state.value.filter { it.alpha3 in wanted }
    }

    override suspend fun playableCountries(unMembersOnly: Boolean): List<Country> =
        state.value.filter { !unMembersOnly || it.isUnMember }

    override suspend fun search(query: String, limit: Int): List<Country> =
        state.value.filter { it.commonName.contains(query, ignoreCase = true) }.take(limit)

    override suspend fun needsSync(): Boolean = state.value.isEmpty()

    override suspend fun sync(force: Boolean): AppResult<Int> {
        syncCount++
        return syncResult
    }
}

class FakeWeatherRepository(
    var result: AppResult<CurrentWeather> = AppResult.Success(sampleWeather),
) : WeatherRepository {

    var calls = 0
        private set

    override suspend fun currentWeather(
        latitude: Double,
        longitude: Double,
    ): AppResult<CurrentWeather> {
        calls++
        return result
    }

    override suspend fun currentWeatherFor(
        capitals: List<Capital>,
    ): AppResult<Map<String, CurrentWeather>> = when (val current = result) {
        is AppResult.Failure -> current
        is AppResult.Success -> AppResult.Success(capitals.associate { it.name to current.data })
    }

    fun failWith(error: AppError) {
        result = AppResult.Failure(error)
    }
}

/** Records what the ViewModel asked for, so the tests can assert on persistence calls */
class FakeGameRepository : GameRepository {

    var dailyResult: AppResult<Round> = AppResult.Failure(AppError.NoCachedData)
    var practiceResult: AppResult<Round> = AppResult.Failure(AppError.NoCachedData)

    val savedProgress = mutableListOf<Round>()
    val recordedResults = mutableListOf<Round>()
    val practiceExclusions = mutableListOf<Set<String>>()
    var dailyCalls = 0
        private set

    override suspend fun dailyRound(): AppResult<Round> {
        dailyCalls++
        return dailyResult
    }

    override suspend fun practiceRound(exclude: Set<String>): AppResult<Round> {
        practiceExclusions += exclude.toSet()
        return practiceResult
    }

    override suspend fun saveProgress(round: Round) {
        savedProgress += round
    }

    override suspend fun recordResult(round: Round) {
        recordedResults += round
    }
}

/** Every stat as a writable flow, so a test can move one number and watch the screen react */
class FakeStatsRepository : StatsRepository {

    val overall = MutableStateFlow(OverallStats())
    val regions = MutableStateFlow<List<RegionAccuracy>>(emptyList())
    val explored = MutableStateFlow<List<ExploredCountry>>(emptyList())
    val mastered = MutableStateFlow(0)
    val streaks = MutableStateFlow(Streaks())

    var resetCount = 0
        private set

    override fun observeOverallStats(): Flow<OverallStats> = overall

    override fun observeRegionAccuracy(): Flow<List<RegionAccuracy>> = regions

    override fun observeExploredCountries(): Flow<List<ExploredCountry>> = explored

    override fun observeMasteredCount(): Flow<Int> = mastered

    override fun observeStreaks(): Flow<Streaks> = streaks

    override suspend fun resetProgress() {
        resetCount++
        overall.value = OverallStats()
        regions.value = emptyList()
        explored.value = emptyList()
        mastered.value = 0
        streaks.value = Streaks()
    }
}

/** Preferences in memory. Writes land at once, so a test never has to wait for the disk */
class FakePreferencesRepository(
    initial: UserPreferences = UserPreferences(),
) : PreferencesRepository {

    private val state = MutableStateFlow(initial)

    override val preferences: Flow<UserPreferences> = state

    override suspend fun setDisplayName(name: String) {
        state.value = state.value.copy(displayName = name.trim())
    }

    override suspend fun setDifficulty(difficulty: Difficulty) {
        state.value = state.value.copy(difficulty = difficulty)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        state.value = state.value.copy(dynamicColor = enabled)
    }

    override suspend fun setMeasurementSystem(system: MeasurementSystem) {
        state.value = state.value.copy(measurementSystem = system)
    }

    override suspend fun setLastCountrySyncAt(epochMillis: Long) {
        state.value = state.value.copy(lastCountrySyncAt = epochMillis)
    }

    override suspend fun clear() {
        state.value = UserPreferences()
    }
}
