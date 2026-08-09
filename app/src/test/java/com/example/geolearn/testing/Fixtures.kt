package com.example.geolearn.testing

import com.example.geolearn.core.time.TimeProvider

/**
 * Loads a JSON fixture from `src/test/resources/fixtures`.
 *
 * These are real REST Countries and Open-Meteo responses captured from the live APIs rather
 * than hand-written samples, so a shape change upstream shows up as a failing test instead of
 * a crash in the field.
 */
fun loadFixture(name: String): String =
    checkNotNull(object {}.javaClass.getResourceAsStream("/fixtures/$name")) {
        "Missing fixture: $name"
    }.bufferedReader().use { it.readText() }

/** A clock the test moves by hand. */
class FakeTimeProvider(
    var nowMillis: Long = 0L,
    var todayEpochDay: Long = 0L,
    var utcOffsetMillis: Long = 0L,
) : TimeProvider {
    override fun nowMillis(): Long = nowMillis
    override fun todayEpochDay(): Long = todayEpochDay
    override fun utcOffsetMillis(): Long = utcOffsetMillis

    fun advanceMillis(delta: Long) {
        nowMillis += delta
    }
}
