package com.example.geolearn.domain.game

import com.example.geolearn.domain.model.Country
import kotlin.random.Random

/**
 * Chooses the mystery country.
 *
 * The daily pick is a pure function of the date, so the same day always yields the same country
 * for a given atlas — the challenge cannot be re-rolled by reinstalling, and the choice is made
 * without a server. The candidate list is sorted first because SQLite makes no promise about row
 * order, and an unstable order would make an otherwise deterministic seed pick different
 * countries on different runs.
 */
object DailyCountryPicker {

    /** Today's country. Null only when there is nothing to choose from */
    fun pickForDay(
        candidates: List<Country>,
        epochDay: Long,
        recentlyUsed: Set<String> = emptySet(),
    ): Country? = pick(candidates, Random(epochDay), recentlyUsed)

    /**
     * A country for a practice round.
     *
     * @param random supplied by the caller so tests can pin the choice
     */
    fun pick(
        candidates: List<Country>,
        random: Random,
        exclude: Set<String> = emptySet(),
    ): Country? {
        if (candidates.isEmpty()) return null

        val ordered = candidates.sortedBy { it.alpha2 }
        // Falling back to the full list matters once a player has seen everything: better to
        // repeat a country than to have nothing to play.
        val pool = ordered.filterNot { it.alpha2 in exclude }.ifEmpty { ordered }

        return pool[random.nextInt(pool.size)]
    }
}
