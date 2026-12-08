package com.batterytwin.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStoreInstance: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val dataStore = context.dataStoreInstance

    companion object {
        private val SAMPLING_INTERVAL = longPreferencesKey("sampling_interval")
        private val SERVICE_RUNNING = booleanPreferencesKey("service_running")
        private val BATTERY_CAPACITY = intPreferencesKey("battery_capacity")
        private val TEMPERATURE_UNIT = stringPreferencesKey("temp_unit")
        private val SHOW_NOTIFICATIONS = booleanPreferencesKey("show_notifications")
        private val AUTO_START_BOOT = booleanPreferencesKey("auto_start_boot")
        private val HAS_SEEN_USAGE_GUIDE = booleanPreferencesKey("has_seen_usage_guide")
    }

    val samplingInterval: Flow<Long> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[SAMPLING_INTERVAL] ?: 30L }

    val isServiceRunning: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[SERVICE_RUNNING] ?: false }

    val batteryCapacity: Flow<Int> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[BATTERY_CAPACITY] ?: 0 }

    val tempUnit: Flow<String> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[TEMPERATURE_UNIT] ?: "C" }

    val showNotifications: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[SHOW_NOTIFICATIONS] ?: true }

    val autoStartBoot: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[AUTO_START_BOOT] ?: false }

    val hasSeenUsageGuide: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[HAS_SEEN_USAGE_GUIDE] ?: false }

    suspend fun setSamplingInterval(seconds: Long) {
        dataStore.edit { it[SAMPLING_INTERVAL] = seconds }
    }

    suspend fun setServiceRunning(running: Boolean) {
        dataStore.edit { it[SERVICE_RUNNING] = running }
    }

    suspend fun setBatteryCapacity(mah: Int) {
        dataStore.edit { it[BATTERY_CAPACITY] = mah }
    }

    suspend fun setTempUnit(unit: String) {
        dataStore.edit { it[TEMPERATURE_UNIT] = unit }
    }

    suspend fun setShowNotifications(show: Boolean) {
        dataStore.edit { it[SHOW_NOTIFICATIONS] = show }
    }

    suspend fun setAutoStartBoot(autoStart: Boolean) {
        dataStore.edit { it[AUTO_START_BOOT] = autoStart }
    }

    suspend fun setHasSeenUsageGuide(seen: Boolean) {
        dataStore.edit { it[HAS_SEEN_USAGE_GUIDE] = seen }
    }
}
