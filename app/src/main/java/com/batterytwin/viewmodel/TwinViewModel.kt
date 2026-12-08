package com.batterytwin.viewmodel

import android.app.Application
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.batterytwin.collectors.*
import com.batterytwin.data.TwinPrefs
import com.batterytwin.domain.twin.*
import com.batterytwin.service.NotificationHelper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class Suggestion(
    val packageName: String,
    val label: String,
    val type: ActivityType,
    val lastUsedMs: Long,
    val isAdded: Boolean = false
)

data class TwinUiState(
    val liveLevel: Int = 0, val charging: Boolean = false,
    val liveMw: Double = 0.0, val calibration: Double = 1.0, val maeMw: Double = 0.0,
    val tasks: List<TwinTask> = emptyList(), val chargeAtMs: Long = 0L, val capacityMah: Int = 5000,
    val result: SimResult? = null, val recs: List<Rec> = emptyList(),
    val calendarTasks: List<TwinTask> = emptyList(),
    val thermalStatus: Int = -1,
    val learnedCapacityMah: Int = 0,
    val suggestions: List<Suggestion> = emptyList(),
    val demo: String? = null
)

class TwinViewModel(app: Application) : AndroidViewModel(app) {
    private val battery = BatteryCollector(app)
    private val ctx = ContextCollector(app)
    private val net = NetworkMonitor(app)
    private val calendar = CalendarCollector(app)
    private val usage = UsageCollector(app)
    private val prefs = TwinPrefs(app)
    private val model = PowerModel()
    private val notif = NotificationHelper(app)

    private val packageToType = mapOf(
        "com.google.android.apps.maps" to ActivityType.NAVIGATION,
        "com.google.android.youtube" to ActivityType.STREAMING,
        "com.netflix.mediaclient" to ActivityType.STREAMING,
        "com.whatsapp" to ActivityType.VIDEO_CALL,
        "com.google.android.apps.tachyon" to ActivityType.VIDEO_CALL,
        "com.android.chrome" to ActivityType.BROWSING,
        "org.mozilla.firefox" to ActivityType.BROWSING,
        "com.facebook.katana" to ActivityType.BROWSING,
        "com.instagram.android" to ActivityType.BROWSING,
        "com.android.camera2" to ActivityType.CAMERA,
        "com.google.android.GoogleCamera" to ActivityType.CAMERA,
        "com.spotify.music" to ActivityType.MUSIC,
        "com.google.android.apps.messaging" to ActivityType.BROWSING,
        "com.supercell.clashofclans" to ActivityType.GAMING
    )

    private fun defaultCharge(): Long {
        val saved = prefs.chargeAtMs
        val now = System.currentTimeMillis()
        return if (saved > now + 20 * 60_000L) saved
        else now + 8 * 3_600_000L
    }

    private val _ui = MutableStateFlow(TwinUiState(
        tasks = prefs.loadTasks(), 
        chargeAtMs = defaultCharge(), 
        capacityMah = prefs.capacityMah
    ))
    val ui: StateFlow<TwinUiState> = _ui.asStateFlow()

    init {
        refreshCalendar()
        viewModelScope.launch {
            var tick = 0
            while (true) {
                val b = withContext(Dispatchers.Default) { battery.collect() }
                val screen = ctx.isScreenOn()
                val thermal = ctx.getThermalStatus()
                val radio = when (net.current()) {
                    NetType.CELLULAR -> 0.5; NetType.WIFI, NetType.OTHER -> 0.25; NetType.NONE -> 0.05
                }
                val predictedRaw = model.raw(if (screen) 0.5 else 0.0, if (screen) 0.25 else 0.05, radio, 0.0)
                
                val measuredMw = 3.85 * b.currentMa
                
                val usable = b.currentMa > 30 && b.currentSource != "measuring…"
                if (!b.isCharging && usable) {
                    model.learn(predictedRaw, measuredMw)
                }

                val oldLevel = _ui.value.liveLevel
                _ui.update { it.copy(
                    liveLevel = b.level, 
                    charging = b.isCharging, 
                    liveMw = measuredMw,
                    calibration = model.calibration, 
                    maeMw = model.maeMw,
                    thermalStatus = thermal,
                    learnedCapacityMah = if (b.capacityMah > 0) b.capacityMah else it.learnedCapacityMah
                ) }
                
                updateSuggestions()
                
                if (tick % 10 == 0 || b.level != oldLevel) {
                    recompute()
                }

                if (tick % 120 == 0) refreshCalendar()
                tick++
                delay(3000)
            }
        }
    }

    private fun updateSuggestions() {
        val now = System.currentTimeMillis()
        val recent = usage.getRecentApps(now - 30 * 60_000L)
        val pm = getApplication<Application>().packageManager
        
        val allPlanned = _ui.value.tasks + _ui.value.calendarTasks
        
        val suggestions = recent.mapNotNull { (pkg, time) ->
            val type = packageToType[pkg] ?: return@mapNotNull null
            // Check if already in tasks and NOT finished
            if (allPlanned.any { it.type == type && it.endMs > now }) return@mapNotNull null
            
            val existing = _ui.value.suggestions.firstOrNull { it.packageName == pkg }
            if (existing?.isAdded == true) return@mapNotNull existing

            try {
                val info = pm.getApplicationInfo(pkg, 0)
                val label = pm.getApplicationLabel(info).toString()
                if (label == pkg || label.isBlank()) return@mapNotNull null
                Suggestion(pkg, label, type, time)
            } catch (e: Exception) { null }
        }.distinctBy { it.type }
        
        _ui.update { it.copy(suggestions = suggestions) }
    }

    fun refreshCalendar() {
        if (ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.READ_CALENDAR) 
            == PackageManager.PERMISSION_GRANTED) {
            val events = calendar.getEvents()
            _ui.update { it.copy(calendarTasks = events) }
            recompute()
        }
    }

    fun recompute() {
        val s = _ui.value
        viewModelScope.launch(Dispatchers.Default) {
            val now = System.currentTimeMillis()
            val start = s.liveLevel.toDouble()
            val cap = prefs.capacityMah
            
            // Simulator only cares about tasks that haven't finished yet
            val allTasks = (s.tasks + s.calendarTasks)
                .filter { it.endMs > now }
                .distinctBy { it.startMs }.sortedBy { it.startMs }
            
            val res = Simulator.run(model, start, cap, now, s.chargeAtMs, allTasks)
            val recs = Simulator.recommend(model, start, cap, now, s.chargeAtMs, allTasks, res)
            
            _ui.update { it.copy(result = res, recs = recs, capacityMah = cap) }
            
            if (shouldAlert(s, res, now)) {
                notif.showWarning(res)
                prefs.lastAlertMs = now
            }
        }
    }

    private fun shouldAlert(s: TwinUiState, r: SimResult, now: Long): Boolean {
        if (s.charging || s.liveLevel <= 0) return false
        if (r.verdict != Verdict.WILL_NOT_MAKE_IT) return false
        val fail = r.failTimeMs ?: return false
        val minHours = s.liveLevel / 100.0 * s.capacityMah * 3.85 / 6000.0
        if ((fail - now) / 3_600_000.0 < minHours * 0.8) return false
        if (now - prefs.lastAlertMs < 2 * 3600_000L) return false
        return true
    }

    fun addTask(type: ActivityType, startInMin: Int, durationMin: Int, onWifi: Boolean) {
        val now = System.currentTimeMillis()
        val startMs = now + startInMin * 60_000L
        if (_ui.value.tasks.any { it.type == type && it.startMs == startMs }) return
        val t = TwinTask(System.nanoTime(), type, startMs, durationMin, onWifi)
        val list = (_ui.value.tasks + t).sortedBy { it.startMs }
        
        prefs.saveTasks(list)
        _ui.update { it.copy(tasks = list) }
        recompute()
    }

    fun addSuggestion(suggestion: Suggestion) {
        val updated = _ui.value.suggestions.map { 
            if (it.packageName == suggestion.packageName) it.copy(isAdded = true) else it
        }
        _ui.update { it.copy(suggestions = updated) }
        addTask(suggestion.type, 0, 60, false)
        viewModelScope.launch {
            delay(2500)
            _ui.update { it.copy(suggestions = it.suggestions.filterNot { s -> s.packageName == suggestion.packageName && s.isAdded }) }
        }
    }

    fun removeTask(id: Long) {
        val list = _ui.value.tasks.filterNot { it.id == id }
        prefs.saveTasks(list)
        _ui.update { it.copy(tasks = list) }
        recompute()
    }

    fun setChargeInHours(h: Int) {
        val at = System.currentTimeMillis() + h * 3_600_000L
        prefs.chargeAtMs = at
        _ui.update { it.copy(chargeAtMs = at) }
        recompute()
    }

    fun setCapacity(mah: Int) {
        if (mah < 1000) return
        prefs.capacityMah = mah
        _ui.update { it.copy(capacityMah = mah) }
        recompute()
    }

    fun loadDemo(key: String) {
        val now = System.currentTimeMillis()
        val demoTasks = when (key) {
            "Commute" -> listOf(
                TwinTask(1, ActivityType.MUSIC, now + 10 * 60000, 45, false),
                TwinTask(2, ActivityType.BROWSING, now + 15 * 60000, 30, false)
            )
            "Travel day" -> listOf(
                TwinTask(3, ActivityType.NAVIGATION, now + 30 * 60000, 120, false),
                TwinTask(4, ActivityType.CAMERA, now + 180 * 60000, 60, false),
                TwinTask(5, ActivityType.STREAMING, now + 300 * 60000, 90, true)
            )
            "Gaming evening" -> listOf(
                TwinTask(6, ActivityType.GAMING, now + 60 * 60000, 120, true)
            )
            else -> emptyList()
        }
        _ui.update { it.copy(demo = key, tasks = demoTasks) }
        recompute()
    }

    fun exitDemo() {
        val tasks = prefs.loadTasks()
        _ui.update { it.copy(demo = null, tasks = tasks) }
        recompute()
    }
}
