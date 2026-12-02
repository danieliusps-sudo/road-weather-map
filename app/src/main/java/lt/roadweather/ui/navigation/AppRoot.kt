package lt.roadweather.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import lt.roadweather.domain.repository.AuthState
import lt.roadweather.ui.auth.AuthViewModel
import lt.roadweather.ui.auth.LoginScreen
import lt.roadweather.ui.auth.RegisterScreen
import lt.roadweather.ui.common.FullScreenLoading
import lt.roadweather.ui.map.MapScreen
import lt.roadweather.ui.settings.SettingsScreen

/**
 * Chooses between the signed-out and signed-in graphs.
 *
 * Two separate [NavHost]s rather than one graph with redirects: it makes it
 * structurally impossible to reach the map while signed out, and signing out
 * discards the authenticated back stack instead of leaving screens behind it.
 *
 * [AuthState.Loading] renders a spinner. Without that branch an already
 * signed-in user sees the login screen flash on every cold start while Firebase
 * restores the cached session.
 */
@Composable
fun AppRoot() {
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.authState.collectAsStateWithLifecycle()

    when (authState) {
        AuthState.Loading -> FullScreenLoading()
        AuthState.SignedOut -> SignedOutNavHost(authViewModel)
        is AuthState.SignedIn -> SignedInNavHost(onSignOut = authViewModel::signOut)
    }
}

@Composable
private fun SignedOutNavHost(authViewModel: AuthViewModel) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Destinations.LOGIN) {
        composable(Destinations.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToRegister = { navController.navigate(Destinations.REGISTER) },
            )
        }
        composable(Destinations.REGISTER) {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun SignedInNavHost(onSignOut: () -> Unit) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Destinations.MAP) {
        composable(Destinations.MAP) {
            MapScreen(
                onOpenSettings = { navController.navigate(Destinations.SETTINGS) },
                onSignOut = onSignOut,
            )
        }
        composable(Destinations.SETTINGS) {
            SettingsScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}
