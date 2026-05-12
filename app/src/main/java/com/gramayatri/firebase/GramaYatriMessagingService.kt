package com.gramayatri.firebase

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.gramayatri.MainActivity
import com.gramayatri.R
import com.gramayatri.repository.PreferenceRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private const val TAG = "GramaYatriMessaging"
private const val CHANNEL_ID = "gramayatri_channel"

/**
 * Firebase Cloud Messaging handler.
 * Receives push notifications for route pings and alerts (FR-GY-07, FR-GY-08).
 */
@AndroidEntryPoint
class GramaYatriMessagingService : FirebaseMessagingService() {
    
    @Inject
    lateinit var preferenceRepository: PreferenceRepository

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed token: $token")
        // Topic-based subscriptions used; central token tracking not required for current MVP.
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        Log.d(TAG, "From: ${remoteMessage.from}")

        // Handle data payload (preferred for consistency)
        if (remoteMessage.data.isNotEmpty()) {
            Log.d(TAG, "Message data payload: ${remoteMessage.data}")
            val title = remoteMessage.data["title"] ?: "Bus Alert"
            val body = remoteMessage.data["body"] ?: "New update available"
            val routeId = remoteMessage.data["routeId"]
            
            // Check if user is currently viewing this route
            val currentViewing = preferenceRepository.getCurrentViewingRoute()
            
            if (routeId != null && routeId == currentViewing) {
                Log.d(TAG, "User already viewing route $routeId. Suppressing system notification, showing in-app alert.")
                preferenceRepository.emitForegroundAlert("$title: $body")
            } else {
                showNotification(title, body, routeId)
            }
            
            Log.d("GramaYatriAnalytics", "Event: notification_received | Params: {routeId=$routeId}")
        }

        // Handle notification payload (legacy/fallback)
        remoteMessage.notification?.let {
            Log.d(TAG, "Message Notification Body: ${it.body}")
            if (remoteMessage.data.isEmpty()) {
                showNotification(it.title ?: "Bus Alert", it.body ?: "New update available", null)
            }
        }
    }

    private fun showNotification(title: String, message: String, routeId: String?) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            if (routeId != null) {
                putExtra("routeId", routeId)
            }
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }
}
