package com.gramayatri.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramayatri.data.model.ActivityItem
import com.gramayatri.data.model.ActivityType
import com.gramayatri.data.model.Alert
import com.gramayatri.data.model.Ping
import com.gramayatri.repository.AlertRepository
import com.gramayatri.repository.PingRepository
import com.gramayatri.repository.RouteRepository
import com.gramayatri.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val userName: String = "User",
    val activeAlerts: List<Alert> = emptyList(),
    val recentActivity: List<ActivityItem> = emptyList(),
    val routeCount: Int = 0,
    val pingCount: Int = 0,
    val isAdmin: Boolean = false,
    val isLoading: Boolean = true
)


@HiltViewModel
class HomeViewModel @Inject constructor(
    private val alertRepository: AlertRepository,
    private val pingRepository: PingRepository,
    private val routeRepository: RouteRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            // Combine flows for real-time updates (User + Alerts + Pings + Routes)
            combine(
                userRepository.observeUser(),
                alertRepository.getAllActiveAlerts(),
                pingRepository.observeAllPings(),
                routeRepository.getRoutes()
            ) { user, alerts, pings, routes ->
                
                val routeMap = routes.associateBy { it.routeId }

                // Process activity items (Combine Alerts + Pings)
                val alertActivity = alerts.map { alert ->
                    val routeName = routeMap[alert.routeId]?.routeName ?: "Unknown Route"
                    ActivityItem(
                        id = alert.alertId,
                        message = "[$routeName] ${alert.descriptiveMessage}",
                        timestamp = alert.serverTimestamp,
                        type = ActivityType.ALERT
                    )
                }

                val pingActivity = pings.map { ping ->
                    val routeName = routeMap[ping.routeId]?.routeName ?: "Unknown Route"
                    ActivityItem(
                        id = ping.pingId,
                        message = "${ping.userAlias} reported bus on $routeName",
                        timestamp = ping.serverTimestamp,
                        type = ActivityType.PING
                    )
                }

                val combinedActivity = (alertActivity + pingActivity)
                    .sortedByDescending { it.timestamp }
                    .take(5)

                HomeUiState(
                    userName = user?.alias ?: "Traveler",
                    activeAlerts = alerts,
                    recentActivity = combinedActivity,
                    routeCount = routes.size,
                    pingCount = pings.size,
                    isAdmin = user?.isAdmin ?: false,
                    isLoading = false
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
}
