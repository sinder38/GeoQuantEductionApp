package com.example.geolearn.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/** Attaches REST Countries  token to every out request */
class ApiKeyInterceptor(
    private val apiKeyProvider: () -> String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val apiKey = apiKeyProvider()
        if (apiKey.isBlank()) return chain.proceed(chain.request())

        val authorized = chain.request().newBuilder()
            .header("Authorization", "Bearer $apiKey")
            .build()
        return chain.proceed(authorized)
    }
}
