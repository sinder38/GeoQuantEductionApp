package com.example.geolearn.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.geolearn.R
import kotlin.reflect.KClass
import kotlinx.serialization.Serializable

/** Navigation routes */
@Serializable
data object GameRoute

@Serializable
data object StatisticsRoute

@Serializable
data object AccountRoute

@Serializable
data object SettingsRoute

/** country's detail page */
@Serializable
data class CountryDetailRoute(val alpha2: String)

/** The four destinations shown in the navigation bar */
enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    GAME(
        route = GameRoute,
        routeClass = GameRoute::class,
        labelRes = R.string.destination_game,
        selectedIcon = Icons.Filled.Public,
        unselectedIcon = Icons.Outlined.Public,
    ),
    STATISTICS(
        route = StatisticsRoute,
        routeClass = StatisticsRoute::class,
        labelRes = R.string.destination_statistics,
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
    ),
    ACCOUNT(
        route = AccountRoute,
        routeClass = AccountRoute::class,
        labelRes = R.string.destination_account,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
    ),
    SETTINGS(
        route = SettingsRoute,
        routeClass = SettingsRoute::class,
        labelRes = R.string.destination_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
    ),
}
