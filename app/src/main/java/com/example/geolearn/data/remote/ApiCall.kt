package com.example.geolearn.data.remote

import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** Runs a network call and translates the ways it can fail into [AppError]s */
suspend fun <T> apiCall(block: suspend () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    AppResult.Failure(AppError.Http(e.code(), e.message()))
} catch (e: IOException) {
    AppResult.Failure(AppError.Network(e))
} catch (e: SerializationException) {
    AppResult.Failure(AppError.Serialization(e))
} catch (e: IllegalArgumentException) {
    AppResult.Failure(AppError.Serialization(e))
}
