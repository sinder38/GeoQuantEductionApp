package com.example.geolearn.domain.model

/** Units for the numbers in a clue. The APIs always answer in metric */
enum class MeasurementSystem {
    METRIC,
    IMPERIAL;

    fun temperature(celsius: Double): Double =
        if (this == METRIC) celsius else celsius * 9.0 / 5.0 + 32.0

    fun windSpeed(kmh: Double): Double = if (this == METRIC) kmh else kmh * MILES_PER_KM

    fun area(km2: Double): Double = if (this == METRIC) km2 else km2 * SQ_MILES_PER_SQ_KM

    private companion object {
        const val MILES_PER_KM = 0.621371
        const val SQ_MILES_PER_SQ_KM = 0.386102
    }
}
