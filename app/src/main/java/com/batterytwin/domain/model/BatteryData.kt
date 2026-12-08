package com.batterytwin.domain.model

data class BatteryData(
    val level: Int = 0,
    val isCharging: Boolean = false,
    val plugType: Int = 0,
    val health: Int = 1,
    val voltageV: Float = 0f,
    val temperatureC: Float = 0f,
    val currentMa: Int = 0,
    val temperatureDeciC: Int = 0,
    val voltageMv: Int = 0,
    val currentUa: Long = 0L,
    val chargeCounterUah: Long = 0L,
    val voltageApprox: Boolean = false,
    val currentSource: String = "",
    val voltageSource: String = "",
    val capacityMah: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)
