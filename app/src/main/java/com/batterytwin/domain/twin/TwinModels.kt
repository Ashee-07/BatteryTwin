package com.batterytwin.domain.twin

enum class ActivityType(
    val label: String, val display: Double, val cpu: Double,
    val radio: Double, val gps: Double
) {
    BROWSING("Browsing", .6, .3, .5, 0.0),
    NAVIGATION("Navigation", .7, .4, .4, 1.0),
    VIDEO_CALL("Video call", .6, .7, .9, 0.0),
    STREAMING("Video streaming", .7, .35, .7, 0.0),
    GAMING("Gaming", .9, .9, .3, 0.0),
    MUSIC("Music (screen off)", 0.0, .15, .3, 0.0),
    CAMERA("Camera", .8, .6, .1, 0.0),
    HOTSPOT("Hotspot", 0.0, .4, 1.0, 0.0),
    IDLE("Idle", 0.0, .05, .1, 0.0)
}

data class TwinTask(
    val id: Long, val type: ActivityType,
    val startMs: Long, val durationMin: Int, val onWifi: Boolean
) { val endMs get() = startMs + durationMin * 60_000L }

data class Mods(
    val displayScale: Double = 1.0, val cpuScale: Double = 1.0,
    val radioScale: Double = 1.0, val gpsScale: Double = 1.0,
    val allScale: Double = 1.0
) { companion object { val NONE = Mods() } }

enum class Verdict(val text: String) {
    SAFE("You'll make it"), RISKY("Risky"), WILL_NOT_MAKE_IT("Won't make it")
}

data class SimResult(
    val probability: Double, val verdict: Verdict,
    val endP10: Double, val endP50: Double, val endP90: Double,
    val p10: List<Double>, val p50: List<Double>, val p90: List<Double>,
    val failTimeMs: Long?, val drainByType: Map<String, Double>
)

data class Rec(val title: String, val gainPct: Double, val newProbability: Double)
