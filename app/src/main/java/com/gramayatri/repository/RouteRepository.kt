package com.gramayatri.repository

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.gramayatri.data.model.Route
import com.gramayatri.data.model.Stop
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "RouteRepository"

@Singleton
class RouteRepository @Inject constructor(private val firestore: FirebaseFirestore) {

    fun getRoutes(): Flow<List<Route>> = callbackFlow {
        val listener = firestore.collection("routes")
            // NOTE: orderBy("createdAt") requires a Firestore index.
            // We sort in memory to avoid silent failures when index is missing.
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "getRoutes error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val routes = snapshot?.documents
                    ?.mapNotNull { it.toObject(Route::class.java) }
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                Log.d(TAG, "getRoutes: loaded ${routes.size} routes")
                trySend(routes)
            }
        awaitClose { listener.remove() }
    }

    fun getStops(routeId: String): Flow<List<Stop>> = callbackFlow {
        Log.d(TAG, "getStops: querying stops for routeId=$routeId")

        // No orderBy — sorted in-memory below.
        // Reason: .orderBy("stopOrder") on a subcollection requires a Firestore composite index.
        // Without the index, Firestore returns FAILED_PRECONDITION and stops never load.
        // In-memory sort is functionally identical and always works.
        val listener = firestore.collection("routes")
            .document(routeId)
            .collection("stops")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "getStops ERROR for $routeId: code=${error.code} | ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val stops = snapshot?.documents
                    ?.mapNotNull { doc ->
                        doc.toObject(Stop::class.java)?.also {
                            Log.d(TAG, "  stop → name='${it.stopName}' order=${it.stopOrder} time=${it.avgTravelTimeMins}mins")
                        }
                    }
                    ?.sortedBy { it.stopOrder }   // ✅ Sort in-memory, no index needed
                    ?: emptyList()

                Log.d(TAG, "getStops: emitting ${stops.size} stops for $routeId")
                trySend(stops)
            }

        awaitClose { listener.remove() }
    }
}
