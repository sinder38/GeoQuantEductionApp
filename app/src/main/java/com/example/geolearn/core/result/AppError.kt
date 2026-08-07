package com.example.geolearn.core.result

sealed interface AppError {

    /** Some network error. Retrying may succeed */
    data class Network(val cause: Throwable? = null) : AppError

    /** The server answered, but not with a 200 status */
    data class Http(val code: Int, val message: String? = null) : AppError

    data class Serialization(val cause: Throwable? = null) : AppError

    /** bro check local.properties` */
    data object MissingApiKey : AppError

    /** Nothing cached locally and the network could not fill the gap. */
    data object NoCachedData : AppError

    data class Unknown(val cause: Throwable? = null) : AppError
}
