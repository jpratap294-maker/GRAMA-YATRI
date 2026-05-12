package com.gramayatri.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.gramayatri.navigation.Screen
import com.gramayatri.ui.theme.PrimaryGreen
import com.gramayatri.viewmodel.AuthViewModel
import com.gramayatri.viewmodel.AuthViewModel.AuthState

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    navController: NavController,
    startRouteId: String? = null,
    onRouteIdConsumed: () -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel()
) {
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    // Prefer passed startRouteId, fallback to preference
    val finalRouteId = startRouteId ?: viewModel.getLastRouteId()
    var startAnimation by remember { mutableStateOf(false) }

    val alphaAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 1000)
    )

    val scaleAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.8f,
        animationSpec = tween(durationMillis = 1000)
    )

    LaunchedEffect(Unit) {
        startAnimation = true
    }

    var hasNavigated by remember { mutableStateOf(false) }
    
    // Minimum splash duration and navigation trigger
    LaunchedEffect(sessionState.authState) {
        if (hasNavigated) return@LaunchedEffect
        

        when (sessionState.authState) {
            AuthState.LOGGED_IN -> {
                hasNavigated = true
                if (finalRouteId != null) {
                    navController.navigate(Screen.RouteTimeline.createRoute(finalRouteId)) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                        launchSingleTop = true
                    }
                    onRouteIdConsumed()
                } else {
                    val dest = if (sessionState.isAdmin) Screen.AdminDashboard.route else Screen.Home.route
                    navController.navigate(dest) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            AuthState.NEEDS_ALIAS -> {
                hasNavigated = true
                navController.navigate(Screen.SetAlias.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                    launchSingleTop = true
                }
            }
            AuthState.LOGGED_OUT -> {
                hasNavigated = true
                navController.navigate(Screen.Welcome.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                    launchSingleTop = true
                }
            }
            AuthState.LOADING -> {
                // Wait for state to resolve
            }
        }
    }

    // Modern Premium Splash UI
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(PrimaryGreen, Color(0xFF1B5E20))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.DirectionsBus,
                contentDescription = null,
                modifier = Modifier.size(100.dp),
                tint = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Grama-Yatri",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Text(
                text = "Connecting Villages, Empowering People",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp
            )
        }
        Text(
            text = "MindMatrix VTU Internship",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .alpha(alphaAnim)
        )
    }
}
