package com.example.geolearn.core.di

import com.example.geolearn.core.time.SystemTimeProvider
import com.example.geolearn.core.time.TimeProvider
import com.example.geolearn.data.local.preferences.UserPreferencesDataSource
import com.example.geolearn.data.repository.CountryRepositoryImpl
import com.example.geolearn.data.repository.GameRepositoryImpl
import com.example.geolearn.data.repository.StatsRepositoryImpl
import com.example.geolearn.data.repository.WeatherRepositoryImpl
import com.example.geolearn.domain.repository.CountryRepository
import com.example.geolearn.domain.repository.GameRepository
import com.example.geolearn.domain.repository.PreferencesRepository
import com.example.geolearn.domain.repository.StatsRepository
import com.example.geolearn.domain.repository.WeatherRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds each domain repository interface to its data-layer implementation */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindCountryRepository(impl: CountryRepositoryImpl): CountryRepository

    @Binds
    @Singleton
    abstract fun bindWeatherRepository(impl: WeatherRepositoryImpl): WeatherRepository

    @Binds
    @Singleton
    abstract fun bindStatsRepository(impl: StatsRepositoryImpl): StatsRepository

    @Binds
    @Singleton
    abstract fun bindGameRepository(impl: GameRepositoryImpl): GameRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: UserPreferencesDataSource): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider
}
