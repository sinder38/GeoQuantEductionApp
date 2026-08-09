package com.example.geolearn.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {

    @Test
    fun `system follows the platform either way`() {
        assertTrue(ThemeMode.SYSTEM.resolveDark(systemInDark = true))
        assertFalse(ThemeMode.SYSTEM.resolveDark(systemInDark = false))
    }

    @Test
    fun `an explicit choice overrides the platform`() {
        assertTrue(ThemeMode.DARK.resolveDark(systemInDark = false))
        assertFalse(ThemeMode.LIGHT.resolveDark(systemInDark = true))
    }
}
