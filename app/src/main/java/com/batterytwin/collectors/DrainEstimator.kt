package com.batterytwin.collectors
import kotlin.math.abs
class DrainEstimator {
    private data class Pt(val ts: Long, val v: Long)
    private val counterChanges = ArrayDeque<Pt>()
    private val levelChanges = ArrayDeque<Pt>()
    private var lastCounter = -1L
    private var lastLevel = -1
    private var lastCharging: Boolean? = null
    private var lastFeed = 0L
    private var cached: Pair<Int, String>? = null
    var capacityMah = 5000
        private set
    @Synchronized
    fun update(ts: Long, level: Int, counterUah: Long, charging: Boolean): Pair<Int, String>? {
        if (ts - lastFeed < 1000) return cached
        lastFeed = ts
        if (lastCharging != null && lastCharging != charging) reset()
        lastCharging = charging
        if (counterUah > 0 && level in 10..100) {
            val est = (counterUah / 1000.0 / (level / 100.0)).toInt()
            if (est in 1500..9000) capacityMah = est
        }
        if (counterUah > 0 && counterUah != lastCounter) { counterChanges.addLast(Pt(ts, counterUah)); lastCounter = counterUah }
        if (level != lastLevel) { levelChanges.addLast(Pt(ts, level.toLong())); lastLevel = level }
        while (counterChanges.size > 1 && ts - counterChanges.first().ts > 10 * 60_000L) counterChanges.removeFirst()
        while (levelChanges.size > 1 && ts - levelChanges.first().ts > 30 * 60_000L) levelChanges.removeFirst()
        cached = compute(ts)
        return cached
    }
    private fun compute(ts: Long): Pair<Int, String>? {
        if (counterChanges.isNotEmpty()) {
            val last = counterChanges.last()
            if (ts - last.ts > 120_000L) return 0 to "counter-flat"
            if (counterChanges.size >= 2) {
                val a = counterChanges.first()
                val hours = (last.ts - a.ts) / 3_600_000.0
                if (hours >= 20.0 / 3600) {
                    val ma = abs(last.v - a.v) / 1000.0 / hours
                    if (ma in 1.0..8000.0) return ma.toInt() to "counter"
                }
            }
        }
        if (levelChanges.size >= 2) {
            val a = levelChanges.first(); val b = levelChanges.last()
            val hours = (b.ts - a.ts) / 3_600_000.0
            if (hours >= 5.0 / 60) {
                val ma = abs(b.v - a.v) / 100.0 * capacityMah / hours
                if (ma > 0) return ma.toInt() to "level"
            }
        }
        return null
    }
    private fun reset() { counterChanges.clear(); levelChanges.clear(); lastCounter = -1L; lastLevel = -1; cached = null }
}
object SharedDrain { val estimator = DrainEstimator() }
