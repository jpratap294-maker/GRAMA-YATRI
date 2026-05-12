package com.gramayatri.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.gramayatri.data.model.Ping
import com.gramayatri.data.model.PingType
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PingRepository @Inject constructor(private val database: FirebaseDatabase) {

    /**
     * Observe live pings for a route from Realtime Database.
     * On permission error (e.g. mock auth), emits empty list instead of crashing.
     */
    fun observePings(routeId: String): Flow<List<Ping>> = callbackFlow {
        val reference = database.getReference("pings/$routeId")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val pings = snapshot.children.mapNotNull { it.getValue(Ping::class.java) }
                trySend(pings)
            }

            override fun onCancelled(error: DatabaseError) {
                // If permission denied (e.g. mock auth), don't crash — emit empty
                trySend(emptyList())
            }
        }

        reference.addValueEventListener(listener)
        awaitClose { reference.removeEventListener(listener) }
    }

    /**
     * Submit a ping using Firebase ServerValue.TIMESTAMP (BR-01: never client time).
     * Uses a map so the server-side timestamp is written atomically.
     */
    suspend fun submitPing(
        routeId: String,
        stopId: String,
        userAlias: String,
        pingType: PingType
    ): Result<Unit> {
        return try {
            val reference = database.getReference("pings/$routeId").push()
            val pingId = reference.key ?: ""

            // Use a plain map so we can use ServerValue.TIMESTAMP (BR-01)
            val pingMap = mapOf(
                "pingId" to pingId,
                "routeId" to routeId,
                "stopId" to stopId,
                "userAlias" to userAlias,
                "pingType" to pingType.name,
                "serverTimestamp" to ServerValue.TIMESTAMP,
                "isArchived" to false
            )

            reference.setValue(pingMap).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Observe ALL pings across all routes (flattened).
     * Used for the global community feed on HomeScreen.
     */
    fun observeAllPings(): Flow<List<Ping>> = callbackFlow {
        val reference = database.getReference("pings")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val allPings = snapshot.children.flatMap { routeSnapshot ->
                    routeSnapshot.children.mapNotNull { it.getValue(Ping::class.java) }
                }
                trySend(allPings)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }

        reference.addValueEventListener(listener)
        awaitClose { reference.removeEventListener(listener) }
    }
}
