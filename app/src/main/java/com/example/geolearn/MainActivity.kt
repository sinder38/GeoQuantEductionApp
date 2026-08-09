package com.example.geolearn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.geolearn.ui.AppearanceViewModel
import com.example.geolearn.ui.GeoLearnApp
import com.example.geolearn.ui.theme.GeoLearnTheme
import dagger.hilt.android.AndroidEntryPoint

/** The only Activity; everything past this is Compose navigation */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appearanceViewModel: AppearanceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appearance by appearanceViewModel.appearance.collectAsStateWithLifecycle()
            val darkTheme = appearance.themeMode.resolveDark(isSystemInDarkTheme())

            // The bars are transparent, so their icons follow the app's theme, not the system's
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }

            GeoLearnTheme(
                themeMode = appearance.themeMode,
                dynamicColor = appearance.dynamicColor,
            ) {
                GeoLearnApp()
            }
        }
    }
}
