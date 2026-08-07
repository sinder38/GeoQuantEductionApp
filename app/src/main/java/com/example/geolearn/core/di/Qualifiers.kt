package com.example.geolearn.core.di

import javax.inject.Qualifier

/** The dispatcher for disk and network work. Injected so tests can substitute a test one. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** Retrofit configured for REST Countries (authenticated). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CountriesRetrofit

/** Retrofit configured for Open-Meteo (no auth). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class WeatherRetrofit
