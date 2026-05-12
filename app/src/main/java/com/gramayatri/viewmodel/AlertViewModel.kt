package com.gramayatri.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramayatri.data.model.Alert
import com.gramayatri.data.model.AlertType
import com.gramayatri.data.model.Stop
import com.gramayatri.repository.AlertRepository
import com.gramayatri.repository.PreferenceRepository
import com.gramayatri.repository.RouteRepository
import com.gramayatri.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class AlertViewModel @Inject constructor(
    private val alertRepository: AlertRepository,
    private val routeRepository: RouteRepository,
    private val userRepository: UserRepository,
    private val preferenceRepository: PreferenceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AlertUiState>(AlertUiState.Idle)
    val uiState: StateFlow<AlertUiState> = _uiState.asStateFlow()

    private val _stops = MutableStateFlow<List<Stop>>(emptyList())
    val stops: StateFlow<List<Stop>> = _stops.asStateFlow()

    private var lastAlertSubmitTime = 0L

    fun loadStops(routeId: String) {
        viewModelScope.launch {
            routeRepository.getStops(routeId).collect {
                _stops.value = it
            }
        }
    }

    fun submitAlert(
        routeId: String, 
        alertType: AlertType, 
        message: String?,
        startStopName: String? = null,
        endStopName: String? = null
    ) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastAlertSubmitTime < 30000) { // 30s cooldown
            _uiState.value = AlertUiState.Error("Please wait 30 seconds before reporting another alert.")
            return
        }

        viewModelScope.launch {
            _uiState.value = AlertUiState.Loading
            lastAlertSubmitTime = currentTime
            
            val alias = userRepository.getAlias()
            val alert = Alert(
                alertId = UUID.randomUUID().toString(),
                routeId = routeId,
                alertType = alertType.name,
                message = message,
                reporterAlias = alias,
                serverTimestamp = System.currentTimeMillis(),
                startStopName = startStopName,
                endStopName = endStopName
            )
            
            val result = alertRepository.submitAlert(alert)
            if (result.isSuccess) {
                preferenceRepository.logEvent("alert_reported", mapOf(
                    "route_id" to routeId,
                    "alert_type" to alertType.name
                ))
                _uiState.value = AlertUiState.Success
            } else {
                _uiState.value = AlertUiState.Error(result.exceptionOrNull()?.message ?: "Unknown error")
            }
        }
    }

    fun resetState() {
        _uiState.value = AlertUiState.Idle
    }
}

sealed class AlertUiState {
    object Idle : AlertUiState()
    object Loading : AlertUiState()
    object Success : AlertUiState()
    data class Error(val message: String) : AlertUiState()
}
