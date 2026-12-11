package com.domodash.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "domodash_settings")

data class ServerConfig(
    val baseUrl: String = "http://192.168.1.100:8080/",
    val username: String = "",
    val password: String = "",
    val wakeOnMotionEnabled: Boolean = true,
    val dimTimeoutSeconds: Int = 30,
    val motionSensitivity: Int = 25 // 1-100 (wyższa wartość = większa czułość)
)

class SettingsDataStore(private val context: Context) {

    companion object {
        private val KEY_BASE_URL = stringPreferencesKey("base_url")
        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_PASSWORD = stringPreferencesKey("password")
        private val KEY_WAKE_MOTION = booleanPreferencesKey("wake_on_motion_enabled")
        private val KEY_DIM_TIMEOUT = intPreferencesKey("dim_timeout_seconds")
        private val KEY_MOTION_SENSITIVITY = intPreferencesKey("motion_sensitivity")
    }

    val serverConfigFlow: Flow<ServerConfig> = context.dataStore.data.map { prefs ->
        ServerConfig(
            baseUrl = prefs[KEY_BASE_URL] ?: "http://192.168.1.100:8080/",
            username = prefs[KEY_USERNAME] ?: "",
            password = prefs[KEY_PASSWORD] ?: "",
            wakeOnMotionEnabled = prefs[KEY_WAKE_MOTION] ?: true,
            dimTimeoutSeconds = prefs[KEY_DIM_TIMEOUT] ?: 30,
            motionSensitivity = prefs[KEY_MOTION_SENSITIVITY] ?: 25
        )
    }

    suspend fun saveConfig(
        baseUrl: String,
        username: String,
        password: String,
        wakeOnMotionEnabled: Boolean,
        dimTimeoutSeconds: Int,
        motionSensitivity: Int
    ) {
        val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        context.dataStore.edit { prefs ->
            prefs[KEY_BASE_URL] = normalizedUrl
            prefs[KEY_USERNAME] = username
            prefs[KEY_PASSWORD] = password
            prefs[KEY_WAKE_MOTION] = wakeOnMotionEnabled
            prefs[KEY_DIM_TIMEOUT] = dimTimeoutSeconds.coerceIn(5, 600)
            prefs[KEY_MOTION_SENSITIVITY] = motionSensitivity.coerceIn(5, 95)
        }
    }
}
