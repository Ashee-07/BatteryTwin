package com.batterytwin.domain.twin

import java.util.Calendar
import kotlin.math.*
import kotlin.random.Random

object Simulator {
    private const val STEP_MS = 5 * 60_000L
    private const val NOMINAL_V = 3.85

    private fun gauss(r: Random): Double {
        val u1 = r.nextDouble().coerceAtLeast(1e-9); val u2 = r.nextDouble()
        return sqrt(-2 * ln(u1)) * cos(2 * PI * u2)
    }

    fun run(
        model: PowerModel, startLevel: Double, capacityMah: Int,
        nowMs: Long, chargeAtMs: Long, tasks: List<TwinTask>,
        mods: Mods = Mods.NONE, trials: Int = 300
    ): SimResult {
        val steps = (((chargeAtMs - nowMs) / STEP_MS).toInt()).coerceIn(1, 288)
        val capMwh = capacityMah * NOMINAL_V
        val cal = Calendar.getInstance()

        val power = DoubleArray(steps); val label = Array(steps) { "Routine" }
        for (s in 0 until steps) {
            val t = nowMs + s * STEP_MS + STEP_MS / 2
            val active = tasks.filter { t >= it.startMs && t < it.endMs }
            if (active.isNotEmpty()) {
                val idle = model.idlePower(mods)
                val extra = active.drop(1).sumOf { (model.powerFor(it.type, it.onWifi, mods) - idle).coerceAtLeast(0.0) }
                power[s] = model.powerFor(active[0].type, active[0].onWifi, mods) + extra * 0.6
                label[s] = active[0].type.label
            } else {
                cal.timeInMillis = t
                power[s] = model.baselinePower(cal.get(Calendar.HOUR_OF_DAY), mods)
            }
        }

        val drain = HashMap<String, Double>()
        for (s in 0 until steps)
            drain.merge(label[s], power[s] * (STEP_MS / 3_600_000.0) / capMwh * 100, Double::plus)

        val sigma = 0.12 + min(0.2, model.maeMw / 1500.0)
        val rnd = Random(42)
        val levels = Array(trials) { DoubleArray(steps + 1) }
        val failTimes = ArrayList<Long>()
        for (tr in 0 until trials) {
            val k = exp(gauss(rnd) * sigma)
            var lv = startLevel; levels[tr][0] = lv; var failed = false
            for (s in 0 until steps) {
                val jitter = 1 + gauss(rnd) * 0.12
                lv -= power[s] * k * jitter * (STEP_MS / 3_600_000.0) / capMwh * 100
                levels[tr][s + 1] = lv
                if (!failed && lv <= 0) { failed = true; failTimes.add(nowMs + (s + 1) * STEP_MS) }
            }
        }

        fun pct(col: Int, q: Double): Double {
            val arr = DoubleArray(trials) { levels[it][col] }.also { it.sort() }
            return arr[((trials - 1) * q).roundToInt()]
        }
        val p10 = List(steps + 1) { pct(it, 0.10) }
        val p50 = List(steps + 1) { pct(it, 0.50) }
        val p90 = List(steps + 1) { pct(it, 0.90) }

        val prob = 1.0 - failTimes.size.toDouble() / trials
        val verdict = when {
            prob >= 0.9 -> Verdict.SAFE
            prob >= 0.5 -> Verdict.RISKY
            else -> Verdict.WILL_NOT_MAKE_IT
        }
        val failAt = if (failTimes.isNotEmpty()) failTimes.sorted()[failTimes.size / 2] else null
        return SimResult(prob, verdict, p10.last(), p50.last(), p90.last(), p10, p50, p90, failAt, drain)
    }

    private data class Option(
        val title: String, val mods: Mods = Mods.NONE,
        val tasks: (List<TwinTask>) -> List<TwinTask> = { it }, val chargeShiftMs: Long = 0
    )

    fun recommend(
        model: PowerModel, startLevel: Double, capacityMah: Int,
        nowMs: Long, chargeAtMs: Long, tasks: List<TwinTask>, base: SimResult
    ): List<Rec> {
        val options = listOf(
            Option("Lower screen brightness by 30%", Mods(displayScale = 0.7)),
            Option("Use Wi-Fi instead of mobile data", tasks = { l -> l.map { it.copy(onWifi = true) } }),
            Option("Turn on Battery Saver", Mods(cpuScale = 0.75, radioScale = 0.8, allScale = 0.92)),
            Option("Use offline maps (less GPS and data)", Mods(gpsScale = 0.5, radioScale = 0.85)),
            Option("Charge 1 hour earlier", chargeShiftMs = -3_600_000L)
        )
        return options.mapNotNull { o ->
            val newCharge = chargeAtMs + o.chargeShiftMs
            if (newCharge <= nowMs + 15 * 60_000L) return@mapNotNull null
            val r = run(model, startLevel, capacityMah, nowMs, newCharge, o.tasks(tasks), o.mods)
            val gain = r.endP50 - base.endP50
            val dProb = r.probability - base.probability
            if (gain < 1.0 && dProb < 0.05) null else Rec(o.title, gain, r.probability)
        }.sortedByDescending { it.newProbability * 100 + it.gainPct }.take(4)
    }
}
