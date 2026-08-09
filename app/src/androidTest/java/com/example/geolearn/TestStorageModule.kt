package com.example.geolearn

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.example.geolearn.core.di.ApplicationScope
import com.example.geolearn.core.di.DatabaseModule
import com.example.geolearn.data.local.GeoLearnDatabase
import com.example.geolearn.data.local.dao.CountryDao
import com.example.geolearn.data.local.dao.DailyChallengeDao
import com.example.geolearn.data.local.dao.GuessDao
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Singleton

/**
 * Replaces the production storage bindings for instrumented tests.
 *
 * Hilt builds a fresh component for every test method, which would otherwise open a second
 * DataStore over the same file while the first is still live — DataStore rejects that outright
 * ("There are multiple DataStores active for the same file"). Giving each test its own file,
 * and an in-memory database, also keeps tests from inheriting each other's state.
 *
 * Only storage is swapped: the network stack, repositories and mappers under test are the real
 * ones, and they still talk to the live APIs.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestStorageModule {

    private val instanceCounter = AtomicInteger()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GeoLearnDatabase =
        Room.inMemoryDatabaseBuilder(context, GeoLearnDatabase::class.java)
            .allowMainThreadQueries()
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
        context.cacheDir.resolve("test-prefs-${instanceCounter.incrementAndGet()}.preferences_pb")
    }
}
