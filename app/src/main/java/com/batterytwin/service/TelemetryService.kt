package com.batterytwin.service

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.batterytwin.MainActivity
import com.batterytwin.collectors.*
import com.batterytwin.data.database.BatteryDatabase
import com.batterytwin.data.database.Sample
import com.batterytwin.data.repository.SettingsRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class TelemetryService : Service() {

    companion object {
        const val ACTION_START = "com.batterytwin.ACTION_START"
        const val ACTION_STOP = "com.batterytwin.ACTION_STOP"
        private const val CHANNEL_ID = "telemetry_channel"
        private const val NOTIF_ID = 1
        private const val TAG = "BatteryTwin"

        // survives service death, so state writes are never cancelled
        private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var samplingJob: Job? = null

    private lateinit var battery: BatteryCollector
    private lateinit var ctx: ContextCollector
    private lateinit var usage: UsageCollector
    private lateinit var net: NetworkMonitor
    private lateinit var db: BatteryDatabase
    private lateinit var settings: SettingsRepository

    override fun onCreate() {
        super.onCreate()
        battery = BatteryCollector(this)
        ctx = ContextCollector(this)
        usage = UsageCollector(this)
        net = NetworkMonitor(this)
        db = BatteryDatabase.getDatabase(this)
        settings = SettingsRepository(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            samplingJob?.cancel()
            appScope.launch { settings.setServiceRunning(false) }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        showForeground()                       // always, whatever the notification setting
        appScope.launch { settings.setServiceRunning(true) }
        startSampling()
        return START_STICKY
    }

    private fun showForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Telemetry", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("BatteryTwin")
            .setContentText("Learning your battery usage")
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)  // replace with your own icon later
            .setContentIntent(open)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun startSampling() {
        if (samplingJob?.isActive == true) return      // no duplicate loops
        samplingJob = scope.launch {
            while (isActive) {
                try {
                    saveSample()
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.e(TAG, "Sample failed", t)
                }
                val sec = try { settings.samplingInterval.first() } catch (_: Throwable) { 30L }
                delay(sec.coerceAtLeast(5L) * 1000L)
            }
        }
    }

    private suspend fun saveSample() {
        val b = battery.collect()
        db.batteryDao().insertSample(
            Sample(
                ts = System.currentTimeMillis(),
                level = b.level,
                currentUa = if (b.currentUa != 0L) b.currentUa else b.currentMa * 1000L,
                chargeCounterUah = b.chargeCounterUah,
                voltageMv = b.voltageMv,
                tempDeciC = b.temperatureDeciC,
                plugged = b.plugType,
                screenOn = ctx.isScreenOn(),
                brightness = ctx.getScreenBrightness(),
                netType = net.current().name,
                thermalStatus = ctx.getThermalStatus(),
                topApp = usage.getForegroundApp()
            )
        )
        Log.d(TAG, "Saved sample: ${b.level}% ${b.voltageV}V ${b.currentMa}mA")
    }

    override fun onDestroy() {
        samplingJob?.cancel()
        scope.cancel()
        appScope.launch { settings.setServiceRunning(false) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
