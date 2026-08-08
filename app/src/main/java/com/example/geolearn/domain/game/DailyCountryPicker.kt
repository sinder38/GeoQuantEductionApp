package com.example.geolearn.domain.game

import com.example.geolearn.domain.model.Country
import kotlin.random.Random

/** Chooses the mystery country */
object DailyCountryPicker {

    /** Today's country. Null only when there is nothing to choose from */
    fun pickForDay(
        candidates: List<Country>,
        epochDay: Long,
        recentlyUsed: Set<String> = emptySet(),
    ): Country? = pick(candidates, Random(epochDay), recentlyUsed)

    /** A country for a practice round */
    fun pick(
        candidates: List<Country>,
        random: Random,
        exclude: Set<String> = emptySet(),
    ): Country? {
        if (candidates.isEmpty()) return null

        val ordered = candidates.sortedBy { it.alpha2 }
        // Falling back to the full list, once a player has seen everything
        val pool = ordered.filterNot { it.alpha2 in exclude }.ifEmpty { ordered }

        return pool[random.nextInt(pool.size)]
    }
}
