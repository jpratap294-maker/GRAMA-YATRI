package com.gramayatri.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramayatri.data.model.PingType
import com.gramayatri.repository.PingRepository
import com.gramayatri.repository.PreferenceRepository
import com.gramayatri.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class PingResult {
    object Idle : PingResult()
    object Loading : PingResult()
    object Success : PingResult()
    data class Error(val message: String) : PingResult()
}

@HiltViewModel
class PingViewModel @Inject constructor(
    private val pingRepository: PingRepository,
    private val userRepository: UserRepository,
    private val preferenceRepository: PreferenceRepository
) : ViewModel() {

    var pingResult by mutableStateOf<PingResult>(PingResult.Idle)
        private set

    private var lastSubmitTime = 0L

    fun submitPing(routeId: String, stopId: String, type: PingType) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastSubmitTime < 10000) { // 10 second cooldown
            pingResult = PingResult.Error("Please wait a few seconds before pinging again.")
            return
        }

        viewModelScope.launch {
            pingResult = PingResult.Loading
            lastSubmitTime = currentTime
            val alias = userRepository.getAlias()
            val result = pingRepository.submitPing(
                routeId = routeId,
                stopId = stopId,
                userAlias = alias,
                pingType = type
            )
            pingResult = if (result.isSuccess) {
                preferenceRepository.logEvent("ping_submitted", mapOf(
                    "route_id" to routeId,
                    "stop_id" to stopId,
                    "ping_type" to type.name
                ))
                PingResult.Success
            } else {
                PingResult.Error(result.exceptionOrNull()?.message ?: "Failed to send ping")
            }
        }
    }

    fun resetResult() {
        pingResult = PingResult.Idle
    }
}
