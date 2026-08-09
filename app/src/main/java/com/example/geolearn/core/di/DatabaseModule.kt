package com.example.geolearn.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.geolearn.data.local.GeoLearnDatabase
import com.example.geolearn.data.local.dao.CountryDao
import com.example.geolearn.data.local.dao.DailyChallengeDao
import com.example.geolearn.data.local.dao.GuessDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

/** Provides the Room database, its DAOs, and the DataStore preferences file */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GeoLearnDatabase =
        Room.databaseBuilder(context, GeoLearnDatabase::class.java, GeoLearnDatabase.NAME)
            .build()

    @Provides
    fun provideCountryDao(database: GeoLearnDatabase): CountryDao = database.countryDao()

    @Provides
    fun provideGuessDao(database: GeoLearnDatabase): GuessDao = database.guessDao()

    @Provides
    fun provideDailyChallengeDao(database: GeoLearnDatabase): DailyChallengeDao =
        database.dailyChallengeDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) {
        context.preferencesDataStoreFile(PREFERENCES_NAME)
    }

    private const val PREFERENCES_NAME = "geolearn_preferences"
}
