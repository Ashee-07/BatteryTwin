package com.batterytwin.ui.dashboard

import com.batterytwin.domain.model.BatteryData

private fun measuring(d: BatteryData) =
    d.currentSource == "measuring…" || d.currentSource.isEmpty()

private fun flat(d: BatteryData) =
    d.currentSource.endsWith("flat")

fun currentText(d: BatteryData?): String = when {
    d == null || measuring(d) -> "…"
    flat(d) -> "<30 mA"
    else -> "${d.currentMa} mA"
}

fun powerText(d: BatteryData?): String = when {
    d == null || measuring(d) -> "Measuring…"
    flat(d) -> "Topping off"
    else -> "${(d.voltageV * d.currentMa).toInt()} mW"
}

fun chargeLabel(d: BatteryData?): String {
    if (d == null) return ""
    if (!d.isCharging) return "Discharging"

    val mw = d.voltageV * d.currentMa

    return when {
        measuring(d) -> "Charging"
        flat(d) -> "Topping off"
        mw >= 10_000 -> "Fast charging"
        mw >= 5_000 -> "Charging"
        else -> "Slow charging"
    }
}
