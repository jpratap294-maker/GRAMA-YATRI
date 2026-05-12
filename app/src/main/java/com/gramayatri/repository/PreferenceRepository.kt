package com.gramayatri.repository

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferenceRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("gramayatri_prefs", Context.MODE_PRIVATE)
    
    private val _foregroundAlerts = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val foregroundAlerts = _foregroundAlerts.asSharedFlow()

    fun emitForegroundAlert(message: String) {
        _foregroundAlerts.tryEmit(message)
    }

    fun saveLastRouteId(routeId: String) {
        prefs.edit().putString("last_route_id", routeId).apply()
        logEvent("route_viewed", mapOf("routeId" to routeId))
    }

    fun getLastRouteId(): String? {
        return prefs.getString("last_route_id", null)
    }

    fun clearLastRouteId() {
        prefs.edit().remove("last_route_id").apply()
    }

    fun setCurrentViewingRoute(routeId: String?) {
        prefs.edit().putString("current_viewing_route", routeId).apply()
    }

    fun getCurrentViewingRoute(): String? {
        return prefs.getString("current_viewing_route", null)
    }

    fun saveUserAlias(alias: String) {
        prefs.edit().putString("user_alias", alias).apply()
    }

    fun getUserAlias(): String? {
        return prefs.getString("user_alias", null)
    }

    fun saveIsAdmin(isAdmin: Boolean) {
        prefs.edit().putBoolean("is_admin", isAdmin).apply()
    }

    fun getIsAdmin(): Boolean {
        return prefs.getBoolean("is_admin", false)
    }

    fun saveDummyUid(uid: String?) {
        if (uid == null) {
            prefs.edit().remove("dummy_uid").apply()
        } else {
            prefs.edit().putString("dummy_uid", uid).apply()
        }
    }

    fun getDummyUid(): String? {
        return prefs.getString("dummy_uid", null)
    }

    fun clearUserData() {
        prefs.edit()
            .remove("user_alias")
            .remove("is_admin")
            .remove("last_route_id")
            .apply()
    }

    fun logEvent(name: String, params: Map<String, String> = emptyMap()) {
        Log.d("GramaYatriAnalytics", "Event: $name | Params: $params")
    }
}
