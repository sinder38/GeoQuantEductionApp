package com.example.geolearn.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.geolearn.domain.model.ThemeMode

// Static fallback palettes for API < 31 or when the player turns dynamic colour off.

private val LightColors = lightColorScheme(
    primary = OceanBlue40,
    onPrimary = Color.White,
    primaryContainer = OceanBlue90,
    onPrimaryContainer = OceanBlue10,
    secondary = Sand40,
    onSecondary = Color.White,
    secondaryContainer = Sand90,
    onSecondaryContainer = Sand10,
    tertiary = Terrain40,
    onTertiary = Color.White,
    tertiaryContainer = Terrain90,
    onTertiaryContainer = Terrain10,
    error = Error40,
    onError = Color.White,
    errorContainer = Error90,
    onErrorContainer = Error10,
    background = Surface99,
    onBackground = OnSurface10,
    surface = Surface99,
    onSurface = OnSurface10,
    surfaceVariant = SurfaceVariant90,
    onSurfaceVariant = OnSurfaceVariant30,
    outline = Outline50,
)

private val DarkColors = darkColorScheme(
    primary = OceanBlue80,
    onPrimary = OceanBlue20,
    primaryContainer = OceanBlue30,
    onPrimaryContainer = OceanBlue90,
    secondary = Sand80,
    onSecondary = Sand20,
    secondaryContainer = Sand30,
    onSecondaryContainer = Sand90,
    tertiary = Terrain80,
    onTertiary = Terrain20,
    tertiaryContainer = Terrain30,
    onTertiaryContainer = Terrain90,
    error = ErrorDark80,
    onError = Error10,
    errorContainer = ErrorDark30,
    onErrorContainer = Error90,
    background = SurfaceDark10,
    onBackground = OnSurfaceDark90,
    surface = SurfaceDark10,
    onSurface = OnSurfaceDark90,
    surfaceVariant = SurfaceVariantDark30,
    onSurfaceVariant = OnSurfaceVariantDark80,
    outline = OutlineDark60,
)

/** Semantic colours the explored map needs that Material's scheme has no slot for */
data class GeoLearnColors(
    val mastered: Color,
    val seen: Color,
)

val LocalGeoLearnColors = staticCompositionLocalOf {
    GeoLearnColors(mastered = MasteredGreen, seen = SeenAmber)
}

/** App-wide Material theme; wraps every screen from MainActivity down */
@Composable
fun GeoLearnTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = themeMode.resolveDark(isSystemInDarkTheme())

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    val geoColors = if (darkTheme) {
        GeoLearnColors(mastered = MasteredGreenDark, seen = SeenAmberDark)
    } else {
        GeoLearnColors(mastered = MasteredGreen, seen = SeenAmber)
    }

    CompositionLocalProvider(LocalGeoLearnColors provides geoColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
