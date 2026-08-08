package com.example.geolearn.domain.game

import com.example.geolearn.domain.model.Country
import java.text.Normalizer
import java.util.Locale

/**
 * Name lookup for the guess field.
 *
 * Matching happens on a folded key rather than the display name, so a player typing `cote
 * divoire` on a phone keyboard still finds Côte d'Ivoire. The keys are computed once when the
 * atlas arrives because the alternative — folding roughly 1,200 names on every keystroke — is
 * real work to be doing on the main thread.
 *
 * This deliberately does not go through [com.example.geolearn.domain.repository.CountryRepository]'s
 * SQL `LIKE` search: that matches the stored spelling, accents and apostrophes included, which
 * is exactly what a player cannot type.
 */
class CountryIndex(countries: List<Country>) {

    private class Entry(
        val country: Country,
        val commonKey: String,
        val allKeys: List<String>,
    )

    private val entries: List<Entry> = countries.map { country ->
        Entry(
            country = country,
            commonKey = fold(country.commonName),
            allKeys = country.acceptedNames.map(::fold).filter { it.isNotEmpty() }.distinct(),
        )
    }

    private val byCode: Map<String, Country> = countries.associateBy { it.alpha2 }

    val size: Int get() = entries.size

    /** Turns a stored alpha-2 code back into a country, for showing guesses already ruled out */
    fun byAlpha2(alpha2: String): Country? = byCode[alpha2]

    /** Best matches for a partially typed name, closest first */
    fun suggestions(query: String, limit: Int = DEFAULT_SUGGESTION_LIMIT): List<Country> {
        val key = fold(query)
        if (key.isEmpty()) return emptyList()

        return entries
            .mapNotNull { entry -> rank(key, entry)?.let { rank -> rank to entry.country } }
            .sortedWith(compareBy({ it.first }, { it.second.commonName }))
            .take(limit)
            .map { it.second }
    }

    /** The country a typed name refers to exactly, or null when it names nothing */
    fun resolve(query: String): Country? {
        val key = fold(query)
        if (key.isEmpty()) return null
        return entries.firstOrNull { entry -> entry.allKeys.any { it == key } }?.country
    }

    /** Lower is better; null means no match at all */
    private fun rank(key: String, entry: Entry): Int? = when {
        entry.commonKey == key -> 0
        entry.allKeys.any { it == key } -> 1
        entry.commonKey.startsWith(key) -> 2
        entry.allKeys.any { it.startsWith(key) } -> 3
        entry.commonKey.contains(key) -> 4
        entry.allKeys.any { it.contains(key) } -> 5
        else -> null
    }

    companion object {
        const val DEFAULT_SUGGESTION_LIMIT = 6

        private val NON_ALPHANUMERIC = Regex("[^a-z0-9]")

        /**
         * Folds a name to its comparison key: accents stripped, case dropped, and every space,
         * hyphen and apostrophe removed so that punctuation a player omits cannot cause a miss.
         */
        fun fold(raw: String): String = Normalizer
            .normalize(raw, Normalizer.Form.NFD)
            .lowercase(Locale.ROOT)
            .replace(NON_ALPHANUMERIC, "")
    }
}
