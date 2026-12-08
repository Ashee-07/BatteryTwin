package com.batterytwin.collectors

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.Log
import com.batterytwin.domain.model.BatteryData
import java.io.File
import kotlin.math.abs

class BatteryCollector(private val context: Context) {

    private val bm =
        context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    private val drain = SharedDrain.estimator
    private val recentMa = ArrayDeque<Int>()
    private var lastLog = 0L

    private fun sysfs(vararg paths: String): Long? {
        for (p in paths) {
            try {
                val v = File(p).readText().trim().toLongOrNull()
                if (v != null && v != 0L) return v
            } catch (_: Throwable) {
            }
        }
        return null
    }

    fun collect(): BatteryData {

        val i: Intent? = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val rawLevel = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1

        val level =
            if (rawLevel >= 0 && scale > 0) rawLevel * 100 / scale
            else bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plug = i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val health = i?.getIntExtra(BatteryManager.EXTRA_HEALTH, 1) ?: 1

        val isCharging =
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plug != 0

        val tempRaw =
            i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

        // Voltage
        val rawMv =
            i?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        val sysV = sysfs(
            "/sys/class/power_supply/battery/voltage_now",
            "/sys/class/power_supply/bms/voltage_now",
            "/sys/class/power_supply/battery/batt_vol"
        )

        var voltageV = 0f
        var vApprox = false
        var vSrc = ""

        if (sysV != null && sysV > 0) {
            voltageV = when {
                sysV > 100_000 -> sysV / 1_000_000f
                sysV > 1_000 -> sysV / 1_000f
                else -> sysV.toFloat()
            }
            vSrc = "sysfs"
        } else if (rawMv >= 1000) {
            voltageV = rawMv / 1000f
            vApprox = rawMv % 100 == 0
            vSrc = "broadcast"
        }

        if (voltageV < 2.5f) {
            voltageV = 3.45f + level / 100f * 0.75f
            vApprox = true
            vSrc = "estimate"
        }

        // Current
        val counter = bm.getLongProperty(
            BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER
        ).takeIf {
            it != Long.MIN_VALUE
        } ?: 0L

        val derived = drain.update(
            System.currentTimeMillis(),
            level,
            counter,
            isCharging
        )

        var gaugeSrc = "gauge"

        var rawUa: Long? = bm.getLongProperty(
            BatteryManager.BATTERY_PROPERTY_CURRENT_NOW
        ).takeIf {
            it != 0L && it != Long.MIN_VALUE
        }

        if (rawUa == null) {
            rawUa = bm.getLongProperty(
                BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE
            ).takeIf {
                it != 0L && it != Long.MIN_VALUE
            }
        }

        if (rawUa == null) {
            val s = sysfs(
                "/sys/class/power_supply/battery/current_now",
                "/sys/class/power_supply/bms/current_now",
                "/sys/class/power_supply/battery/batt_current_now"
            )

            if (s != null) {
                rawUa = s
                gaugeSrc = "sysfs"
            }
        }

        val gaugeMa = rawUa?.let {
            val a = abs(it)
            (if (a < 20) a else a / 1000).toInt()
        }

        val gaugeValid = gaugeMa != null && gaugeMa >= 5

        val currentMa: Int
        val src: String

        when {
            gaugeValid -> {
                recentMa.addLast(gaugeMa!!)
                if (recentMa.size > 5) recentMa.removeFirst()

                currentMa = recentMa.average().toInt()
                src = gaugeSrc
            }

            derived != null -> {
                currentMa = derived.first
                src = "derived-${derived.second}"
            }

            else -> {
                currentMa = 0
                src = "measuring…"
            }
        }

        val now = System.currentTimeMillis()

        if (now - lastLog > 5000) {
            lastLog = now

            Log.d(
                "BatteryTwin",
                "V=$voltageV ($vSrc) | rawUa=$rawUa " +
                "counter=$counter derived=$derived -> " +
                "${currentMa}mA [$src]"
            )
        }

        return BatteryData(
            level = level,
            isCharging = isCharging,
            plugType = plug,
            health = health,
            voltageV = voltageV,
            temperatureC = tempRaw / 10f,
            currentMa = currentMa,
            temperatureDeciC = tempRaw,
            voltageMv = rawMv,
            currentUa = rawUa ?: 0L,
            chargeCounterUah = counter,
            voltageApprox = vApprox,
            currentSource = src,
            voltageSource = vSrc,
            capacityMah = drain.capacityMah,
            timestamp = now
        )
    }
}
