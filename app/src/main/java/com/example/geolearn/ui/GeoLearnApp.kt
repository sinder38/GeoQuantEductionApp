package com.example.geolearn.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.geolearn.ui.account.AccountScreen
import com.example.geolearn.ui.game.GameScreen
import com.example.geolearn.ui.navigation.AccountRoute
import com.example.geolearn.ui.navigation.GameRoute
import com.example.geolearn.ui.navigation.SettingsRoute
import com.example.geolearn.ui.navigation.StatisticsRoute
import com.example.geolearn.ui.navigation.TopLevelDestination
import com.example.geolearn.ui.settings.SettingsScreen
import com.example.geolearn.ui.statistics.StatisticsScreen

/** Root composable: bottom/rail navigation plus the four top-level screens */
@Composable
fun GeoLearnApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    NavigationSuiteScaffold(
        modifier = modifier,
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = currentDestination
                    ?.hierarchy
                    ?.any { it.hasRoute(destination.routeClass) } == true

                item(
                    selected = selected,
                    onClick = { navController.navigateToTopLevel(destination) },
                    icon = {
                        Icon(
                            imageVector = if (selected) {
                                destination.selectedIcon
                            } else {
                                destination.unselectedIcon
                            },
                            // The label below is already read out
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(destination.labelRes)) },
                )
            }
        },
    ) {
        NavHost(
            navController = navController,
            startDestination = GameRoute,
        ) {
            composable<GameRoute> { GameScreen() }
            composable<StatisticsRoute> { StatisticsScreen() }
            composable<AccountRoute> { AccountScreen() }
            composable<SettingsRoute> { SettingsScreen() }
        }
    }
}

private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
