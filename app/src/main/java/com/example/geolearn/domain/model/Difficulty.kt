package com.example.geolearn.domain.model

/** Contry pool size */
enum class Difficulty(val unMembersOnly: Boolean) {
    /** UN member states only */
    STANDARD(unMembersOnly = true),

    /** Every country with a flag, a capital and a population, territories included */
    EXPERT(unMembersOnly = false),
}
