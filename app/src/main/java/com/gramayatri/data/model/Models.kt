package com.gramayatri.data.model

import com.google.firebase.firestore.PropertyName
import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * User domain model — mirrors Firestore Users collection (SRD Section 8.1)
 * SECURITY: phone_hash only. Phone number NEVER stored (NFR-SEC-01 / BR-01)
 */
@Keep
@IgnoreExtraProperties
data class User(
    val userId: String = "",           // Firebase Auth UID
    val alias: String = "",            // Max 20 chars, alphanumeric (FR-GY-02)
    val phoneHash: String = "",        // SHA-256 hash (NFR-SEC-01)
    val email: String? = null,         // Added for email auth
    val subscribedRoutes: List<String> = emptyList(), // Max 5 (FR-GY-10)
    val fcmToken: String = "",         // Updated on every app launch
    val createdAt: Long = 0L,
    
    @get:PropertyName("isAdmin")
    @set:PropertyName("isAdmin")
    var isAdmin: Boolean = false,      // admin: true → shows Admin Dashboard
    
    val verifiedVia: String = "NONE"   // Added for hybrid auth: PHONE, EMAIL, BOTH
)

data class Route(
    val routeId: String = "",
    val routeName: String = "",        // Max 60 chars (FR-GY-11)
    val routeNumber: String = "",      // UNIQUE, max 10 chars
    val createdBy: String = "",
    val createdAt: Long = 0L,
    val stopCount: Int = 0,
    val lastPingTime: Long? = null     // For "Last ping X mins ago" display
)

@Keep
@IgnoreExtraProperties
data class Stop(
    val stopId: String = "",
    val stopName: String = "",         // Max 60 chars (FR-GY-12)
    val stopOrder: Int = 0,            // UNIQUE within route, determines timeline order
    val avgTravelTimeMins: Int = 0,    // Minutes from previous stop. First stop = 0
    val routeId: String = ""
)

@Keep
@IgnoreExtraProperties
data class Ping(
    var pingId: String = "",
    var routeId: String = "",
    var stopId: String = "",
    var userAlias: String = "",        // Alias at time of submission (immutable — BR-09)
    var pingType: String = PingType.ON_BUS.name, // Stored as String — Firebase can't deserialize enums
    var serverTimestamp: Long = 0L,    // ALWAYS Firebase server time, never client (BR-01)
    @get:PropertyName("isArchived")
    @set:PropertyName("isArchived")
    var isArchived: Boolean = false    // true after 24h
) {
    // Safe computed property: parses the stored string back to PingType enum
    val pingTypeEnum: PingType
        get() = try { PingType.valueOf(pingType) } catch (e: Exception) { PingType.ON_BUS }
}

enum class PingType(val displayName: String) {
    START_TRIP("Bus starting trip"),
    ON_BUS("I am on the bus"),
    JUST_PASSED("Bus just passed me")
}

@Keep
@IgnoreExtraProperties
data class Alert(
    var alertId: String = "",
    var routeId: String = "",
    var alertType: String = AlertType.OTHER.name, // Stored as String for Firebase compatibility
    var message: String? = null,       // Optional, max 150 chars (FR-GY-08)
    var reporterAlias: String = "",
    var serverTimestamp: Long = 0L,
    
    @get:PropertyName("isArchived")
    @set:PropertyName("isArchived")
    var isArchived: Boolean = false,   // true after 4 hours (FR-GY-09)
    
    var startStopName: String? = null, // Added for "delayed between X"
    var endStopName: String? = null    // Added for "delayed between X and Y"
) {
    val alertTypeEnum: AlertType
        get() = try { AlertType.valueOf(alertType) } catch (e: Exception) { AlertType.OTHER }

    val descriptiveMessage: String
        get() {
            val type = alertTypeEnum.displayName
            val context = when {
                !startStopName.isNullOrEmpty() && !endStopName.isNullOrEmpty() -> 
                    " between $startStopName and $endStopName"
                !startStopName.isNullOrEmpty() -> 
                    " near $startStopName"
                else -> ""
            }
            val details = if (!message.isNullOrEmpty()) ": $message" else ""
            return "$type$context$details"
        }
}

enum class AlertType(val displayName: String) {
    CANCELLED("Bus Cancelled"),
    DELAYED("Bus Delayed"),
    DIVERTED("Route Diverted"),
    OTHER("Other")
}

/**
 * Calculated ETA result for display on Route Timeline
 */
data class StopEta(
    val stop: Stop,
    val etaMinutes: Int?,              // null = no active ping / stale / passed
    val expectedTime: Long?,           // Absolute timestamp for "Expected at 10:15 AM"
    val status: EtaStatus
)

enum class EtaStatus {
    ARRIVING,      // ETA available — downstream of pinged stop
    PASSED,        // Stop is at or before pinged stop
    NO_DATA,       // No ping in last 2 hours (BR-03)
    AT_STOP        // Bus is at this stop right now (ETA = 0)
}

data class ActivityItem(
    val id: String,
    val message: String,
    val timestamp: Long,
    val type: ActivityType
)

enum class ActivityType { PING, ALERT }
