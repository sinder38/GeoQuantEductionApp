package com.example.geolearn.core.time

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

interface TimeProvider {

    fun nowMillis(): Long

    /** epoch day - keys for daily challenge */
    fun todayEpochDay(): Long

    /** The device's current offset from UTC in milliseconds */
    fun utcOffsetMillis(): Long
}

/** The zone is read on each call rather than captured once to avoid timezone change errors */
@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {

    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun todayEpochDay(): Long = LocalDate.now(ZoneId.systemDefault()).toEpochDay()

    override fun utcOffsetMillis(): Long =
        ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds * 1_000L
}
