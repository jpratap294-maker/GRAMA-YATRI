package com.gramayatri.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import com.gramayatri.data.model.ActivityItem
import com.gramayatri.data.model.ActivityType
import com.gramayatri.data.model.Alert
import com.gramayatri.data.model.Ping
import com.gramayatri.data.model.PingType
import com.gramayatri.data.model.Stop
import com.gramayatri.repository.AlertRepository
import com.gramayatri.repository.PingRepository
import com.gramayatri.repository.PreferenceRepository
import com.gramayatri.repository.RouteRepository
import com.gramayatri.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "ETAViewModel"

sealed class ETAState {
    object Passed : ETAState()
    data class Upcoming(val minutes: Int, val expectedTime: Long? = null) : ETAState()
    data class AtStop(val lastUpdated: Long, val reportedStopName: String, val expectedTime: Long? = null) : ETAState()
    data class Approaching(val minutes: Int, val lastUpdated: Long, val reportedStopName: String, val expectedTime: Long? = null) : ETAState()
    object NoData : ETAState()
}

@HiltViewModel
class ETAViewModel @Inject constructor(
    private val pingRepository: PingRepository,
    private val routeRepository: RouteRepository,
    private val alertRepository: AlertRepository,
    private val userRepository: UserRepository,
    private val preferenceRepository: PreferenceRepository
) : ViewModel() {

    private val _etaMap = MutableStateFlow<Map<String, ETAState>>(emptyMap())
    val etaMap: StateFlow<Map<String, ETAState>> = _etaMap

    private val _alerts = MutableStateFlow<List<Alert>>(emptyList())
    val alerts: StateFlow<List<Alert>> = _alerts

    private val _stops = MutableStateFlow<List<Stop>?>(null)
    val stops: StateFlow<List<Stop>?> = _stops

    private val _pings = MutableStateFlow<List<Ping>>(emptyList())
    val pings: StateFlow<List<Ping>> = _pings

    private val _recentActivity = MutableStateFlow<List<ActivityItem>>(emptyList())
    val recentActivity: StateFlow<List<ActivityItem>> = _recentActivity

    private var currentRouteId: String? = null
    private var subscribedTopic: String? = null

    fun observeRoute(routeId: String) {
        if (currentRouteId == routeId) return

        Log.d(TAG, "observeRoute: switching from $currentRouteId to $routeId")

        // 1. Unsubscribe from OLD route
        currentRouteId?.let { oldId ->
            val oldTopic = "route_$oldId"
            FirebaseMessaging.getInstance().unsubscribeFromTopic(oldTopic)
            Log.d(TAG, "Unsubscribed from topic: $oldTopic")
            subscribedTopic = null
        }

        // 2. Update current route ID
        currentRouteId = routeId

        // 3. Subscribe to NEW route topic
        val newTopic = "route_$routeId"
        if (subscribedTopic != newTopic) {
            FirebaseMessaging.getInstance().subscribeToTopic(newTopic)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Log.d(TAG, "Subscribed successfully to: $newTopic")
                        subscribedTopic = newTopic
                    } else {
                        Log.e(TAG, "FCM Subscription failed for $newTopic", task.exception)
                    }
                }
        }

        // 4. Persistence & Analytics
        preferenceRepository.saveLastRouteId(routeId)
        preferenceRepository.setCurrentViewingRoute(routeId)

        Log.d(TAG, "observeRoute: fetching data for $routeId")

        viewModelScope.launch {
            routeRepository.getStops(routeId).collect { stopsList ->
                _stops.value = stopsList
                _etaMap.value = calculateETA(stopsList, _pings.value)
            }
        }

        viewModelScope.launch {
            pingRepository.observePings(routeId).collect { pings ->
                _pings.value = pings
                _etaMap.value = calculateETA(_stops.value, pings)
                updateActivity()
            }
        }

        viewModelScope.launch {
            alertRepository.getActiveAlerts(routeId).collect { activeAlerts ->
                val fourHoursAgo = System.currentTimeMillis() - (4 * 60 * 60 * 1000)
                _alerts.value = activeAlerts.filter { it.serverTimestamp > fourHoursAgo }
                updateActivity()
            }
        }
    }

    fun startTrip() {
        val routeId = currentRouteId ?: return
        val firstStop = _stops.value?.minByOrNull { it.stopOrder } ?: return

        viewModelScope.launch {
            val userAlias = userRepository.getAlias()
            pingRepository.submitPing(
                routeId = routeId,
                stopId = firstStop.stopId,
                userAlias = userAlias,
                pingType = com.gramayatri.data.model.PingType.START_TRIP
            )
        }
    }

    private fun updateActivity() {
        val alertsList: List<Alert> = _alerts.value
        val pingsList: List<Ping> = _pings.value
        
        val alertActivity = alertsList.map { alert ->
            ActivityItem(
                id = alert.alertId,
                message = alert.descriptiveMessage,
                timestamp = alert.serverTimestamp,
                type = ActivityType.ALERT
            )
        }

        val pingActivity = pingsList.map { ping ->
            ActivityItem(
                id = ping.pingId,
                message = "${ping.userAlias} reported bus status",
                timestamp = ping.serverTimestamp,
                type = ActivityType.PING
            )
        }

        val combined: List<ActivityItem> = alertActivity + pingActivity
        _recentActivity.value = combined
            .sortedByDescending { it.timestamp }
            .take(5)
    }

    override fun onCleared() {
        super.onCleared()
        preferenceRepository.setCurrentViewingRoute(null)
        currentRouteId?.let { routeId ->
            FirebaseMessaging.getInstance().unsubscribeFromTopic("route_$routeId")
            Log.d(TAG, "onCleared: Unsubscribed from topic: route_$routeId")
        }
    }

    private fun calculateETA(
        stops: List<Stop>?,
        pings: List<Ping>
    ): Map<String, ETAState> {
        if (stops.isNullOrEmpty()) return emptyMap()

        val latestPing = pings.maxByOrNull { it.serverTimestamp }
        val twoHoursAgo = System.currentTimeMillis() - (2 * 60 * 60 * 1000)
        if (latestPing == null || latestPing.serverTimestamp < twoHoursAgo) {
            return stops.associate { it.stopId to ETAState.NoData }
        }

        val pingIndex = stops.indexOfFirst { it.stopId == latestPing.stopId }
        if (pingIndex == -1) {
            return stops.associate { it.stopId to ETAState.NoData }
        }

        // Search for START_TRIP ping in the same 2-hour window
        val startPing = pings.filter { it.serverTimestamp > twoHoursAgo }
            .find { it.pingTypeEnum == PingType.START_TRIP }
        
        var tripStartTime: Long? = startPing?.serverTimestamp

        // If no START_TRIP but we have a ping at a stop, we can infer start time if we know the stop order
        if (tripStartTime == null && pingIndex >= 0) {
            var minsFromStartToPing = 0
            for (i in 0..pingIndex) {
                minsFromStartToPing += stops[i].avgTravelTimeMins
            }
            tripStartTime = latestPing.serverTimestamp - (minsFromStartToPing * 60 * 1000)
        }

        val result = mutableMapOf<String, ETAState>()
        var cumulativeTimeFromStart = 0

        stops.forEachIndexed { index, stop ->
            // Cumulative time from the VERY BEGINNING of the route
            cumulativeTimeFromStart += stop.avgTravelTimeMins
            val expectedAt = tripStartTime?.let { it + (cumulativeTimeFromStart * 60 * 1000) }

            when {
                // Stops BEFORE the pinged stop are always Passed
                index < pingIndex -> result[stop.stopId] = ETAState.Passed

                // The pinged stop itself
                index == pingIndex -> result[stop.stopId] = when (latestPing.pingTypeEnum) {
                    PingType.START_TRIP  -> ETAState.AtStop(latestPing.serverTimestamp, stop.stopName, expectedAt)
                    PingType.ON_BUS      -> ETAState.AtStop(latestPing.serverTimestamp, stop.stopName, expectedAt)
                    PingType.JUST_PASSED -> ETAState.Passed
                }

                // The stop RIGHT AFTER a JUST_PASSED ping
                index == pingIndex + 1 && latestPing.pingTypeEnum == PingType.JUST_PASSED -> {
                    val minutesToNext = stop.avgTravelTimeMins
                    result[stop.stopId] = ETAState.Approaching(minutesToNext, latestPing.serverTimestamp, latestPing.stopId, expectedAt)
                }

                // All remaining stops: calculate ETA
                else -> {
                    var minsFromPing = 0
                    for (i in (pingIndex + 1)..index) {
                        minsFromPing += stops[i].avgTravelTimeMins
                    }
                    result[stop.stopId] = ETAState.Upcoming(minsFromPing, expectedAt)
                }
            }
        }

        return result
    }
}
