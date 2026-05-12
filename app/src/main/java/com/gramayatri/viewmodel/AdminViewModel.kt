package com.gramayatri.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramayatri.data.model.Route
import com.gramayatri.data.model.Stop
import com.gramayatri.repository.AdminRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject

private const val TAG = "AdminViewModel"

@HiltViewModel
class AdminViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: AdminRepository
) : ViewModel() {

    var errorMessage by mutableStateOf("")
    var successMessage by mutableStateOf("")

    // All routes — single flow, always active
    val routes: StateFlow<List<Route>> = repo.observeRoutes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Per-route stops flow — cached by routeId
    private val stopsCache = mutableMapOf<String, StateFlow<List<Stop>>>()

    fun getStops(routeId: String): StateFlow<List<Stop>> {
        return stopsCache.getOrPut(routeId) {
            repo.observeStops(routeId)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }
    }

    fun createRoute(name: String, number: String, onComplete: () -> Unit) {
        errorMessage = ""
        successMessage = ""

        if (name.isBlank()) {
            errorMessage = "Route name is required"
            return
        }
        if (number.isBlank()) {
            errorMessage = "Route number is required"
            return
        }

        val trimmedName = name.trim()
        val trimmedNumber = number.trim().uppercase()

        // ✅ Uniqueness check — prevent duplicates before writing to Firestore
        val existingRoutes = routes.value
        
        // Check Name
        if (existingRoutes.any { it.routeName.trim().equals(trimmedName, ignoreCase = true) }) {
            errorMessage = "Route name '${trimmedName}' already exists. Please use a unique name."
            Log.w(TAG, "createRoute: Blocked duplicate name $trimmedName")
            return
        }
        
        // Check Number
        if (existingRoutes.any { it.routeNumber.trim().equals(trimmedNumber, ignoreCase = true) }) {
            errorMessage = "Route number '$trimmedNumber' already exists. Please use a unique number."
            Log.w(TAG, "createRoute: Blocked duplicate number $trimmedNumber")
            return
        }

        val route = Route(
            routeId = UUID.randomUUID().toString(),
            routeName = trimmedName,
            routeNumber = trimmedNumber,
            createdAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            try {
                repo.createRoute(route)
                Log.d(TAG, "createRoute: created ${route.routeId} name=${route.routeName}")
                successMessage = "Route '${route.routeName}' created!"
                onComplete()
            } catch (e: Exception) {
                Log.e(TAG, "createRoute failed", e)
                errorMessage = "Failed: ${e.message}"
            }
        }
    }

    fun addStop(
        routeId: String,
        name: String,
        order: Int,
        avgTime: Int,
        existingStops: List<Stop>,
        onComplete: () -> Unit
    ) {
        errorMessage = ""
        successMessage = ""

        if (name.isBlank()) {
            errorMessage = "Stop name is required"
            return
        }

        val expectedOrder = existingStops.size
        if (order != expectedOrder) {
            errorMessage = "Stop order must be sequential. The next stop should be order $expectedOrder."
            return
        }

        // First stop (order=0) must have 0 travel time
        if (order == 0 && avgTime != 0) {
            errorMessage = "The first stop (Order 0) must have 0 travel time."
            return
        }
        if (order > 0 && avgTime <= 0) {
            errorMessage = "Travel time must be greater than 0 for all stops after the first."
            return
        }

        val stop = Stop(
            stopId = UUID.randomUUID().toString(),
            stopName = name.trim(),
            stopOrder = order,
            avgTravelTimeMins = avgTime,
            routeId = routeId
        )

        viewModelScope.launch {
            try {
                repo.addStop(routeId, stop)
                Log.d(TAG, "addStop: added '${stop.stopName}' order=${stop.stopOrder}")
                successMessage = "Stop '${stop.stopName}' added!"
                onComplete()
            } catch (e: Exception) {
                Log.e(TAG, "addStop failed", e)
                errorMessage = "Failed: ${e.message}"
            }
        }
    }

    fun deleteRoute(routeId: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                repo.deleteRoute(routeId)
                Log.d(TAG, "deleteRoute: deleted $routeId")
                successMessage = "Route deleted successfully"
                onComplete()
            } catch (e: Exception) {
                Log.e(TAG, "deleteRoute failed", e)
                errorMessage = "Delete failed: ${e.message}"
            }
        }
    }

    fun deleteStop(routeId: String, stopId: String) {
        viewModelScope.launch {
            try {
                repo.deleteStop(routeId, stopId)
                Log.d(TAG, "deleteStop: deleted $stopId from $routeId")
                successMessage = "Stop deleted"
            } catch (e: Exception) {
                Log.e(TAG, "deleteStop failed", e)
                errorMessage = "Delete failed: ${e.message}"
            }
        }
    }

    fun seedKarnatakaRoutes() {
        viewModelScope.launch {
            try {
                val jsonString = context.assets.open("routes.json").bufferedReader().use { it.readText() }
                val jsonObject = JSONObject(jsonString)
                val routesArray = jsonObject.getJSONArray("karnataka_bus_routes")

                val existingRoutes = routes.value
                var addedCount = 0

                for (i in 0 until routesArray.length()) {
                    val routeObj = routesArray.getJSONObject(i)
                    val number = routeObj.getString("route_number")
                    val name = routeObj.getString("route_name")
                    val stopsArray = routeObj.getJSONArray("stops")

                    // Skip if route already exists (by number or name)
                    if (existingRoutes.any { it.routeNumber == number || it.routeName == name }) {
                        continue
                    }

                    val routeId = UUID.randomUUID().toString()
                    val route = Route(
                        routeId = routeId,
                        routeName = name,
                        routeNumber = number,
                        createdAt = System.currentTimeMillis() + (i * 100)
                    )
                    repo.createRoute(route)
                    addedCount++

                    for (j in 0 until stopsArray.length()) {
                        val stopName = stopsArray.getString(j)
                        val avgTime = if (j == 0) 0 else {
                            if (name.contains("Bengaluru") && stopsArray.length() > 8) 45 else 25
                        }
                        val stop = Stop(
                            stopId = UUID.randomUUID().toString(),
                            stopName = stopName,
                            stopOrder = j,
                            avgTravelTimeMins = avgTime,
                            routeId = routeId
                        )
                        repo.addStop(routeId, stop)
                    }
                }

                successMessage = if (addedCount > 0) {
                    "$addedCount New Routes Seeded Successfully!"
                } else {
                    "All routes from JSON are already in the system."
                }
            } catch (e: Exception) {
                Log.e(TAG, "Seeding failed", e)
                errorMessage = "Seeding failed: ${e.message}"
            }
        }
    }

    fun clearMessages() {
        errorMessage = ""
        successMessage = ""
    }
}
