package com.example.geolearn.ui.account

import com.example.geolearn.data.local.projection.ExploredCountry
import com.example.geolearn.domain.model.Country

/** How well the player knows a country */
enum class ExploreStatus {
    /** Never come up in a round */
    UNSEEN,

    /** Came up, but was never guessed right */
    SEEN,

    /** Guessed right at least once */
    MASTERED,
}

data class ExploredEntry(
    val alpha2: String,
    val commonName: String,
    val flagEmoji: String,
    val status: ExploreStatus,
)

data class ExploredRegion(
    val region: String,
    val entries: List<ExploredEntry>,
) {
    val masteredCount: Int get() = entries.count { it.status == ExploreStatus.MASTERED }
    val total: Int get() = entries.size
}

/**
 * The whole atlas grouped by region, each country marked with how well it is known.
 * Unseen countries are included on purpose: the point is to show what is left.
 */
fun buildExploredMap(
    countries: List<Country>,
    explored: List<ExploredCountry>,
): List<ExploredRegion> {
    val byCode = explored.associateBy { it.alpha2 }

    return countries
        .groupBy { it.region }
        .map { (region, inRegion) ->
            ExploredRegion(
                region = region,
                entries = inRegion
                    .sortedBy { it.commonName }
                    .map { country ->
                        ExploredEntry(
                            alpha2 = country.alpha2,
                            commonName = country.commonName,
                            flagEmoji = country.flagEmoji,
                            status = byCode[country.alpha2].status(),
                        )
                    },
            )
        }
        // Countries with no region land in a blank group, which belongs at the end
        .sortedWith(compareBy({ it.region.isBlank() }, { it.region }))
}

private fun ExploredCountry?.status(): ExploreStatus = when {
    this == null -> ExploreStatus.UNSEEN
    isMastered -> ExploreStatus.MASTERED
    else -> ExploreStatus.SEEN
}
