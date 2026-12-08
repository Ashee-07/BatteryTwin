package com.batterytwin.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.batterytwin.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val settingsRepository = SettingsRepository(context)
            CoroutineScope(Dispatchers.IO).launch {
                val autoStart = settingsRepository.autoStartBoot.first()
                if (autoStart) {
                    val serviceIntent = Intent(context, TelemetryService::class.java).apply {
                        action = TelemetryService.ACTION_START
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                    settingsRepository.setServiceRunning(true)
                }
            }
        }
    }
}
