package com.gramayatri.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gramayatri.ui.admin.AdminDashboardScreen
import com.gramayatri.ui.admin.CreateRouteScreen
import com.gramayatri.ui.admin.StopManagerScreen
import com.gramayatri.ui.alert.ReportAlertScreen
import com.gramayatri.ui.auth.EmailLoginScreen
import com.gramayatri.ui.auth.EmailSignUpScreen
import com.gramayatri.ui.auth.ForgotPasswordScreen
import com.gramayatri.ui.auth.LoginScreen
import com.gramayatri.ui.auth.OtpVerifyScreen
import com.gramayatri.ui.auth.SetAliasScreen
import com.gramayatri.ui.auth.WelcomeScreen
import com.gramayatri.ui.home.HomeScreen
import com.gramayatri.ui.ping.PingBusScreen
import com.gramayatri.ui.routes.RouteListScreen
import com.gramayatri.ui.routes.RouteTimelineScreen
import com.gramayatri.ui.settings.SettingsScreen
import com.gramayatri.ui.splash.SplashScreen
import com.gramayatri.ui.history.PingHistoryScreen
import com.gramayatri.viewmodel.AuthViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import com.gramayatri.navigation.Screen
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext

/**
 * Central NavGraph for Grama-Yatri.
 *
 * CRITICAL ARCHITECTURE RULE (NFR-SCAL-01 / NFR-MAINT-01):
 * - Composable screens ONLY receive: navController, and display state from ViewModel
 * - NO Firebase calls in ANY composable function
 * - All state flows DOWN from ViewModel via StateFlow / collectAsStateWithLifecycle()
 */
@Composable
fun GramaYatriNavGraph(
    navController: NavHostController,
    startRouteId: String? = null,
    onRouteIdConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val authViewModel: AuthViewModel = hiltViewModel()
    
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {

        // ─── Auth ────────────────────────────────────────────────────────
        composable(Screen.Splash.route) {
            SplashScreen(
                navController = navController,
                startRouteId = startRouteId,
                onRouteIdConsumed = onRouteIdConsumed,
                viewModel = authViewModel
            )
        }

        composable(Screen.Welcome.route) {
            WelcomeScreen(navController = navController)
        }

        composable(Screen.Login.route) {
            LoginScreen(navController = navController, viewModel = authViewModel)
        }

        composable(Screen.EmailLogin.route) {
            EmailLoginScreen(navController = navController, viewModel = authViewModel)
        }

        composable(Screen.EmailSignUp.route) {
            EmailSignUpScreen(navController = navController, viewModel = authViewModel)
        }

        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(navController = navController, viewModel = authViewModel)
        }

        composable(
            route = Screen.OtpVerify.route,
            arguments = listOf(navArgument("phoneNumber") { type = NavType.StringType })
        ) { backStack ->
            val phoneNumber = backStack.arguments?.getString("phoneNumber") ?: ""
            OtpVerifyScreen(navController = navController, phoneNumber = phoneNumber, viewModel = authViewModel)
        }

        composable(Screen.SetAlias.route) {
            SetAliasScreen(
                viewModel = authViewModel,
                onAliasSaved = {
                    val session = authViewModel.sessionState.value
                    val lastRouteId = authViewModel.getLastRouteId()
                    
                    if (session.isAdmin) {
                        navController.navigate(Screen.AdminDashboard.route) {
                            popUpTo(Screen.SetAlias.route) { inclusive = true }
                        }
                    } else {
                        // Home is the root for regular users
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.SetAlias.route) { inclusive = true }
                            launchSingleTop = true
                        }
                        // Push deep link if it was pending
                        if (!lastRouteId.isNullOrBlank()) {
                            navController.navigate(Screen.RouteTimeline.createRoute(lastRouteId)) {
                                launchSingleTop = true
                            }
                            authViewModel.clearLastRouteId()
                        }
                    }
                }
            )
        }

        // ─── Main App ────────────────────────────────────────────────────
        composable(Screen.Home.route) {
            HomeScreen(navController = navController)
        }

        composable(Screen.RouteList.route) {
            RouteListScreen(navController = navController)
        }

        composable(
            route = Screen.RouteTimeline.route,
            arguments = listOf(navArgument("routeId") { type = NavType.StringType })
        ) { backStack ->
            val routeId = backStack.arguments?.getString("routeId") ?: ""
            RouteTimelineScreen(navController = navController, routeId = routeId)
        }

        composable(
            route = Screen.PingBus.route,
            arguments = listOf(navArgument("routeId") { type = NavType.StringType })
        ) { backStack ->
            val routeId = backStack.arguments?.getString("routeId") ?: ""
            PingBusScreen(navController = navController, routeId = routeId)
        }

        composable(
            route = Screen.ReportAlert.route,
            arguments = listOf(navArgument("routeId") { type = NavType.StringType })
        ) { backStack ->
            val routeId = backStack.arguments?.getString("routeId") ?: ""
            ReportAlertScreen(navController = navController, routeId = routeId)
        }

        composable(Screen.PingHistory.route) {
            PingHistoryScreen(navController = navController)
        }

        composable(Screen.UserAddRoute.route) {
            CreateRouteScreen(navController = navController)
        }

        composable(
            route = Screen.UserStopManager.route,
            arguments = listOf(navArgument("routeId") { type = NavType.StringType })
        ) { backStack ->
            val routeId = backStack.arguments?.getString("routeId") ?: ""
            StopManagerScreen(navController = navController, routeId = routeId)
        }

        // ─── Settings ────────────────────────────────────────────────────
        composable(Screen.Settings.route) {
            SettingsScreen(navController = navController)
        }
        
        composable(Screen.HelpFaq.route) {
            com.gramayatri.ui.help.HelpScreen(navController = navController)
        }

        // ─── Admin ───────────────────────────────────────────────────────
        composable(Screen.AdminDashboard.route) {
            AdminDashboardScreen(navController = navController)
        }
        
        composable(Screen.AdminCreateRoute.route) {
            CreateRouteScreen(navController = navController)
        }

        composable(
            route = Screen.AdminStopManager.route,
            arguments = listOf(navArgument("routeId") { type = NavType.StringType })
        ) { backStack ->
            val routeId = backStack.arguments?.getString("routeId") ?: ""
            StopManagerScreen(navController = navController, routeId = routeId)
        }
    }
}
