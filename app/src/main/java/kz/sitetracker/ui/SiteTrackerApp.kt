package kz.sitetracker.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import kz.sitetracker.ui.screens.ConditionsRoute
import kz.sitetracker.ui.screens.SiteForecastRoute

sealed class Screen(val route: String) {
    data object Conditions : Screen("conditions")

    data object SiteForecast : Screen("site/{siteId}") {
        fun create(siteId: Int) = "site/$siteId"
    }
}

@Composable
fun SiteTrackerApp() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Conditions.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Screen.Conditions.route) {
                ConditionsRoute(
                    onOpenSite = { navController.navigate(Screen.SiteForecast.create(it)) },
                    onMessage = showMessage
                )
            }
            composable(
                route = Screen.SiteForecast.route,
                arguments = listOf(navArgument("siteId") { type = NavType.IntType })
            ) {
                SiteForecastRoute(onBack = { navController.popBackStack() })
            }
        }
    }
}
