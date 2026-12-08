package com.batterytwin.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.batterytwin.collectors.*
import com.batterytwin.data.database.Sample
import com.batterytwin.data.export.CsvExporter
import com.batterytwin.data.repository.BatteryRepository
import com.batterytwin.data.repository.SettingsRepository
import com.batterytwin.domain.model.BatteryData
import com.batterytwin.service.TelemetryService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BatteryViewModel(
    private val repository: BatteryRepository,
    private val settingsRepository: SettingsRepository,
    private val batteryCollector: BatteryCollector,
    private val usageCollector: UsageCollector,
    private val contextCollector: ContextCollector,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _isAppLoading = MutableStateFlow(true)
    val isAppLoading: StateFlow<Boolean> = _isAppLoading.asStateFlow()

    val sampleCount: StateFlow<Int> = repository.observeCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentSamples: StateFlow<List<Sample>> = repository.observeLastN(60)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val networkType: StateFlow<NetType> = networkMonitor.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.current())

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(5_000)
        }
    }

    val isServiceRunning: StateFlow<Boolean> = combine(
        settingsRepository.isServiceRunning,
        recentSamples,
        settingsRepository.samplingInterval,
        ticker
    ) { flag, samples, interval, now ->
        val last = samples.maxOfOrNull { it.ts } ?: 0L
        // threshold: interval * 3 + 15 seconds
        flag && now - last < (interval * 3 + 15) * 1000
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val samplingInterval: StateFlow<Long> = settingsRepository.samplingInterval
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 30L)

    val tempUnit: StateFlow<String> = settingsRepository.tempUnit
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "C")

    val autoStartBoot: StateFlow<Boolean> = settingsRepository.autoStartBoot
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val showNotifications: StateFlow<Boolean> = settingsRepository.showNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val batteryCapacity: StateFlow<Int> = settingsRepository.batteryCapacity
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val hasSeenUsageGuide: StateFlow<Boolean> = settingsRepository.hasSeenUsageGuide
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        startLiveUpdates()
        viewModelScope.launch {
            delay(1200) 
            _isAppLoading.value = false
        }
    }

    private fun startLiveUpdates() {
        viewModelScope.launch {
            while (true) {
                val battery = batteryCollector.collect()
                val hasUsage = usageCollector.hasUsageStatsPermission()
                val topApp = if (hasUsage) usageCollector.getForegroundApp() else null
                val screenOn = contextCollector.isScreenOn()
                
                _uiState.update { it.copy(
                    batteryData = battery,
                    hasUsageAccess = hasUsage,
                    topApp = topApp,
                    screenOn = screenOn
                ) }
                delay(1000)
            }
        }
    }

    fun toggleService(context: Context) {
        viewModelScope.launch {
            val currentlyRunning = settingsRepository.isServiceRunning.first()
            val intent = Intent(context, TelemetryService::class.java).apply {
                action = if (currentlyRunning) TelemetryService.ACTION_STOP else TelemetryService.ACTION_START
            }
            
            if (!currentlyRunning) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            settingsRepository.setServiceRunning(!currentlyRunning)
        }
    }

    fun setSamplingInterval(seconds: Long) {
        viewModelScope.launch { settingsRepository.setSamplingInterval(seconds) }
    }

    fun setTempUnit(unit: String) {
        viewModelScope.launch { settingsRepository.setTempUnit(unit) }
    }

    fun setAutoStartBoot(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoStartBoot(enabled) }
    }

    fun setShowNotifications(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowNotifications(enabled) }
    }

    fun setBatteryCapacity(mah: Int) {
        viewModelScope.launch { settingsRepository.setBatteryCapacity(mah) }
    }

    fun dismissUsageGuide() {
        viewModelScope.launch { settingsRepository.setHasSeenUsageGuide(true) }
    }

    fun clearData() {
        viewModelScope.launch { repository.deleteAllSamples() }
    }

    fun exportData(context: Context) {
        viewModelScope.launch {
            val samples = repository.getAllSamplesSync()
            if (samples.isNotEmpty()) {
                CsvExporter(context).exportSamples(samples)
            }
        }
    }

    class Factory(
        private val repository: BatteryRepository,
        private val settingsRepository: SettingsRepository,
        private val batteryCollector: BatteryCollector,
        private val usageCollector: UsageCollector,
        private val contextCollector: ContextCollector,
        private val networkMonitor: NetworkMonitor
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return BatteryViewModel(
                repository, settingsRepository, batteryCollector, 
                usageCollector, contextCollector, networkMonitor
            ) as T
        }
    }
}

data class DashboardUiState(
    val batteryData: BatteryData? = null,
    val hasUsageAccess: Boolean = true,
    val topApp: String? = null,
    val screenOn: Boolean = false
)
