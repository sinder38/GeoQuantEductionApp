package com.example.geolearn.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.geolearn.R
import com.example.geolearn.core.result.AppError

/** Turns an AppError into something a player can read */
@Composable
fun AppError.userMessage(): String = when (this) {
    is AppError.Network -> stringResource(R.string.error_network)
    is AppError.Http -> stringResource(R.string.error_http, code)
    is AppError.Serialization -> stringResource(R.string.error_serialization)
    AppError.MissingApiKey -> stringResource(R.string.error_missing_api_key_body)
    AppError.NoCachedData -> stringResource(R.string.error_no_data)
    is AppError.Unknown -> stringResource(R.string.error_unknown)
}

/** A missing key is a build-configuration problem, so retrying it would achieve nothing. */
val AppError.isRetryable: Boolean
    get() = this != AppError.MissingApiKey
