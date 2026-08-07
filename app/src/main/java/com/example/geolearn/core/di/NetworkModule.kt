package com.example.geolearn.core.di

import com.example.geolearn.BuildConfig
import com.example.geolearn.data.remote.ApiKeyInterceptor
import com.example.geolearn.data.remote.countries.CountriesApi
import com.example.geolearn.data.remote.weather.WeatherApi
import com.example.geolearn.data.repository.CountryRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    @Named(CountryRepositoryImpl.REST_COUNTRIES_API_KEY)
    fun provideRestCountriesApiKey(): String = BuildConfig.RESTCOUNTRIES_API_KEY

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        // The APIs return more fields than the DTO has
        ignoreUnknownKeys = true
        // Use defaults
        coerceInputValues = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor = HttpLoggingInterceptor().apply {
        // level =  HttpLoggingInterceptor.Level.BASIC
        level = HttpLoggingInterceptor.Level.NONE
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(logging: HttpLoggingInterceptor): OkHttpClient =
        // my Http client
        OkHttpClient.Builder()
            .connectTimeout(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

    @Provides
    @Singleton
    @CountriesRetrofit
    fun provideCountriesRetrofit(
        client: OkHttpClient,
        json: Json,
        @Named(CountryRepositoryImpl.REST_COUNTRIES_API_KEY) apiKey: String,
    ): Retrofit {
        // Derived from the shared client so the connection pool and dispatcher are reused.
        val authorizedClient = client.newBuilder()
            .addInterceptor(ApiKeyInterceptor { apiKey })
            .build()

        return Retrofit.Builder()
            .baseUrl(CountriesApi.BASE_URL)
            .client(authorizedClient)
            .addConverterFactory(json.asConverterFactory(JSON_MEDIA_TYPE))
            .build()
    }

    @Provides
    @Singleton
    @WeatherRetrofit
    fun provideWeatherRetrofit(client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(WeatherApi.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory(JSON_MEDIA_TYPE))
            .build()

    @Provides
    @Singleton
    fun provideCountriesApi(@CountriesRetrofit retrofit: Retrofit): CountriesApi =
        retrofit.create(CountriesApi::class.java)

    @Provides
    @Singleton
    fun provideWeatherApi(@WeatherRetrofit retrofit: Retrofit): WeatherApi =
        retrofit.create(WeatherApi::class.java)

    private const val DEFAULT_TIMEOUT_SECONDS = 30L
    private val JSON_MEDIA_TYPE = "application/json".toMediaType()
}
