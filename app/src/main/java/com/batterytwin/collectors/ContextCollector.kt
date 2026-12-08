package com.batterytwin.collectors

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

class ContextCollector(private val context: Context) {

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    fun isScreenOn(): Boolean {
        return powerManager.isInteractive
    }

    fun getScreenBrightness(): Int {
        return try {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        } catch (e: Settings.SettingNotFoundException) {
            -1
        }
    }

    fun getThermalStatus(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            powerManager.currentThermalStatus
        } else {
            -1
        }
    }
}
