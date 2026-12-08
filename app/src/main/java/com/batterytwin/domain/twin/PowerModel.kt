package com.batterytwin.domain.twin

import kotlin.math.abs

/** Component power model (mW) with a per-device calibration factor learned online. */
class PowerModel(
    private val baseMw: Double = 250.0, private val displayMw: Double = 900.0,
    private val cpuMw: Double = 1300.0, private val radioMw: Double = 650.0,
    private val gpsMw: Double = 350.0
) {
    @Volatile var calibration = 1.0
    @Volatile var maeMw = 0.0
    @Volatile var samples = 0

    fun raw(display: Double, cpu: Double, radio: Double, gps: Double) =
        baseMw + displayMw * display + cpuMw * cpu + radioMw * radio + gpsMw * gps

    fun powerFor(t: ActivityType, onWifi: Boolean, m: Mods = Mods.NONE): Double {
        val radio = t.radio * (if (onWifi) 0.45 else 1.0) * m.radioScale
        return calibration * m.allScale * (baseMw + displayMw * t.display * m.displayScale +
                cpuMw * t.cpu * m.cpuScale + radioMw * radio + gpsMw * t.gps * m.gpsScale)
    }

    fun idlePower(m: Mods = Mods.NONE) = powerFor(ActivityType.IDLE, true, m)

    /** Routine baseline for time not covered by a task (more screen time in waking hours). */
    fun baselinePower(hour: Int, m: Mods = Mods.NONE): Double {
        val f = if (hour in 7..23) 0.18 else 0.02
        return idlePower(m) * (1 - f) + powerFor(ActivityType.BROWSING, false, m) * f
    }

    /** Learn from a real reading: predictedRawMw is the uncalibrated prediction. */
    fun learn(predictedRawMw: Double, measuredMw: Double) {
        if (predictedRawMw <= 0 || measuredMw <= 0) return
        val target = (measuredMw / predictedRawMw).coerceIn(0.4, 3.0)
        calibration += 0.03 * (target - calibration)
        val err = abs(measuredMw - predictedRawMw * calibration)
        maeMw = if (samples == 0) err else maeMw * 0.97 + err * 0.03
        samples++
    }
}
