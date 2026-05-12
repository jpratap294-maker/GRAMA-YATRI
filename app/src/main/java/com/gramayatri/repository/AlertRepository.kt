package com.gramayatri.repository
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.gramayatri.data.model.Alert
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "AlertRepository"

@Singleton
class AlertRepository @Inject constructor(private val firestore: FirebaseFirestore) {
    
    fun getActiveAlerts(routeId: String): Flow<List<Alert>> = callbackFlow {
        // FR-GY-09: Alerts archived after 4 hours
        val fourHoursAgo = System.currentTimeMillis() - (4 * 60 * 60 * 1000)
        
        val listener = firestore.collection("alerts")
            .whereEqualTo("routeId", routeId)
            .whereEqualTo("isArchived", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "getActiveAlerts error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                
                val alerts = snapshot?.documents?.mapNotNull { it.toObject(Alert::class.java) }
                    ?.filter { it.serverTimestamp > fourHoursAgo }
                    ?.sortedByDescending { it.serverTimestamp } ?: emptyList()
                
                trySend(alerts)
            }
        
        awaitClose { listener.remove() }
    }

    suspend fun submitAlert(alert: Alert): Result<Unit> = try {
        firestore.collection("alerts")
            .document(alert.alertId)
            .set(alert)
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Log.e(TAG, "submitAlert error: ${e.message}")
        Result.failure(e)
    }

    fun getAllActiveAlerts(): Flow<List<Alert>> = callbackFlow {
        val fourHoursAgo = System.currentTimeMillis() - (4 * 60 * 60 * 1000)
        
        val listener = firestore.collection("alerts")
            .whereEqualTo("isArchived", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "getAllActiveAlerts error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                
                val alerts = snapshot?.documents?.mapNotNull { it.toObject(Alert::class.java) }
                    ?.filter { it.serverTimestamp > fourHoursAgo }
                    ?.sortedByDescending { it.serverTimestamp } ?: emptyList()
                
                trySend(alerts)
            }
        
        awaitClose { listener.remove() }
    }
}
