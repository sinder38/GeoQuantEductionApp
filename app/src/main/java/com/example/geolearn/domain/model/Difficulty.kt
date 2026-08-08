package com.example.geolearn.domain.model

/** How wide the pool of possible mystery countries is */
enum class Difficulty(val unMembersOnly: Boolean) {
    /** UN member states only */
    STANDARD(unMembersOnly = true),

    /** Every country with a flag, a capital and a population, territories included */
    EXPERT(unMembersOnly = false),
}
