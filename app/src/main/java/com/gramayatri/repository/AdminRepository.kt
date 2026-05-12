package com.gramayatri.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.gramayatri.data.model.Route
import com.gramayatri.data.model.Stop
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AdminRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    fun observeRoutes(): Flow<List<Route>> = callbackFlow {
        val listener = firestore.collection("routes")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val routes = snapshot?.documents?.mapNotNull {
                    it.toObject(Route::class.java)
                } ?: emptyList()

                trySend(routes)
            }

        awaitClose { listener.remove() }
    }

    suspend fun createRoute(route: Route) {
        firestore.collection("routes")
            .document(route.routeId)
            .set(route)
            .await()
    }

    suspend fun addStop(routeId: String, stop: Stop) {
        val batch = firestore.batch()
        val stopRef = firestore.collection("routes")
            .document(routeId)
            .collection("stops")
            .document(stop.stopId)
        
        batch.set(stopRef, stop)
        
        // Update stopCount on route document
        val routeRef = firestore.collection("routes").document(routeId)
        batch.update(routeRef, "stopCount", com.google.firebase.firestore.FieldValue.increment(1))
        
        batch.commit().await()
    }

    suspend fun deleteRoute(routeId: String) {
        val batch = firestore.batch()
        
        // 1. Delete route document
        val routeRef = firestore.collection("routes").document(routeId)
        batch.delete(routeRef)
        
        // 2. Delete stops subcollection
        val stopsSnapshot = firestore.collection("routes")
            .document(routeId)
            .collection("stops")
            .get()
            .await()
        stopsSnapshot.documents.forEach { batch.delete(it.reference) }
        
        // 3. Delete associated alerts
        val alertsSnapshot = firestore.collection("alerts")
            .whereEqualTo("routeId", routeId)
            .get()
            .await()
        alertsSnapshot.documents.forEach { batch.delete(it.reference) }
        
        // Commit Firestore batch
        batch.commit().await()
        
        // 4. Delete pings in Realtime DB (outside Firestore batch)
        com.google.firebase.database.FirebaseDatabase.getInstance()
            .getReference("pings")
            .child(routeId)
            .removeValue()
            .await()
    }

    suspend fun deleteStop(routeId: String, stopId: String) {
        val batch = firestore.batch()
        
        val stopRef = firestore.collection("routes")
            .document(routeId)
            .collection("stops")
            .document(stopId)
        
        batch.delete(stopRef)
        
        // Decrement stopCount on route document
        val routeRef = firestore.collection("routes").document(routeId)
        batch.update(routeRef, "stopCount", com.google.firebase.firestore.FieldValue.increment(-1))
        
        batch.commit().await()
    }

    fun observeStops(routeId: String): Flow<List<Stop>> = callbackFlow {
        val listener = firestore.collection("routes")
            .document(routeId)
            .collection("stops")
            .orderBy("stopOrder")
            .addSnapshotListener { snapshot, _ ->
                val stops = snapshot?.documents?.mapNotNull {
                    it.toObject(Stop::class.java)
                } ?: emptyList()

                trySend(stops)
            }

        awaitClose { listener.remove() }
    }
}
