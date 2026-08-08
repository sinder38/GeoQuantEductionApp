package com.example.geolearn.domain.model

/** Which colour scheme to use */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    /** SYSTEM has to ask the platform, the other two already know */
    fun resolveDark(systemInDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemInDark
        LIGHT -> false
        DARK -> true
    }
}
