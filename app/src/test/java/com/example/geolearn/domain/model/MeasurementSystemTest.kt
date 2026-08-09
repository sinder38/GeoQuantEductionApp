package com.example.geolearn.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MeasurementSystemTest {

    @Test
    fun `metric leaves the api values alone`() {
        with(MeasurementSystem.METRIC) {
            assertEquals(21.4, temperature(21.4), TOLERANCE)
            assertEquals(9.3, windSpeed(9.3), TOLERANCE)
            assertEquals(92_090.0, area(92_090.0), TOLERANCE)
        }
    }

    @Test
    fun `freezing and boiling convert to the fahrenheit points everyone knows`() {
        assertEquals(32.0, MeasurementSystem.IMPERIAL.temperature(0.0), TOLERANCE)
        assertEquals(212.0, MeasurementSystem.IMPERIAL.temperature(100.0), TOLERANCE)
    }

    @Test
    fun `minus forty is the same in both scales`() {
        assertEquals(-40.0, MeasurementSystem.IMPERIAL.temperature(-40.0), TOLERANCE)
    }

    @Test
    fun `a hundred km per hour is about sixty two miles per hour`() {
        assertEquals(62.14, MeasurementSystem.IMPERIAL.windSpeed(100.0), 0.01)
    }

    @Test
    fun `portugal's area in square miles`() {
        assertEquals(35_556.0, MeasurementSystem.IMPERIAL.area(92_090.0), 1.0)
    }

    private companion object {
        const val TOLERANCE = 0.0001
    }
}
