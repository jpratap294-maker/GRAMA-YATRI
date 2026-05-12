package com.gramayatri
 
import android.Manifest

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import com.gramayatri.navigation.GramaYatriNavGraph
import com.gramayatri.repository.PreferenceRepository
import com.gramayatri.ui.theme.GramaYatriTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "MainActivity"

/**
 * Single Activity — all navigation handled by Jetpack Navigation Compose.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var alertRepository: com.gramayatri.repository.AlertRepository

    @Inject
    lateinit var preferenceRepository: PreferenceRepository

    @Inject
    lateinit var connectivityObserver: com.gramayatri.service.ConnectivityObserver

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.d(TAG, "Notification permission granted")
        } else {
            Log.w(TAG, "Notification permission denied")
        }
    }

    private var startRouteId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        askNotificationPermission()
        createNotificationChannel()
        
        val routeId = intent.getStringExtra("routeId")
        if (routeId != null) {
            preferenceRepository.saveLastRouteId(routeId)
            startRouteId = routeId
        }

        val snackbarHostState = androidx.compose.material3.SnackbarHostState()

        // Handle foreground alerts suppressed by MessagingService
        lifecycleScope.launch {
            preferenceRepository.foregroundAlerts.collectLatest { message ->
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = androidx.compose.material3.SnackbarDuration.Short
                )
            }
        }

        // Global DB-based Notification Listener
        lifecycleScope.launch {
            var lastAlertTimestamp = System.currentTimeMillis()
            alertRepository.getAllActiveAlerts().collect { alerts ->
                val newAlert = alerts.firstOrNull()
                if (newAlert != null && newAlert.serverTimestamp > lastAlertTimestamp) {
                    lastAlertTimestamp = newAlert.serverTimestamp
                    snackbarHostState.showSnackbar(
                        message = "🚨 New Alert: ${newAlert.alertTypeEnum.displayName} reported by ${newAlert.reporterAlias}",
                        duration = androidx.compose.material3.SnackbarDuration.Long
                    )
                }
            }
        }
        
        enableEdgeToEdge()
        setContent {
            val navController = androidx.navigation.compose.rememberNavController()
            val status by connectivityObserver.observe().collectAsState(
                initial = com.gramayatri.service.ConnectivityObserver.Status.Available
            )

            com.gramayatri.ui.theme.GramaYatriTheme {
                // Root Container — Column avoids nested Scaffold complexities
                Column(modifier = Modifier.fillMaxSize()) {
                    // Global Offline Banner
                    com.gramayatri.ui.components.OfflineBanner(
                        visible = status != com.gramayatri.service.ConnectivityObserver.Status.Available
                    )
                    
                    // Main Content Area
                    Box(modifier = Modifier.weight(1f)) {
                        GramaYatriNavGraph(
                            navController = navController,
                            startRouteId = startRouteId,
                            onRouteIdConsumed = { startRouteId = null }
                        )
                        
                        // Global Snackbar Host
                        androidx.compose.material3.SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent) // Update the intent held by the activity
        val routeId = intent.getStringExtra("routeId")
        if (routeId != null) {
            preferenceRepository.saveLastRouteId(routeId)
            startRouteId = routeId
        }
    }

    private fun askNotificationPermission() {
        // This is only necessary for API level >= 33 (Tiramisu)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                // Permission already granted
            } else {
                // Directly ask for the permission
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "gramayatri_channel",
                "GramaYatri Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for bus delays and incidents"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
