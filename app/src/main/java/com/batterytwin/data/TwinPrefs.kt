package com.batterytwin.data

import android.content.Context
import com.batterytwin.domain.twin.*
import org.json.JSONArray
import org.json.JSONObject

class TwinPrefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("twin_prefs", Context.MODE_PRIVATE)

    var capacityMah: Int
        get() = sp.getInt("cap", 5000)
        set(v) { sp.edit().putInt("cap", v).apply() }

    var chargeAtMs: Long
        get() = sp.getLong("chargeAt", 0L)
        set(v) { sp.edit().putLong("chargeAt", v).apply() }

    var lastAlertMs: Long
        get() = sp.getLong("lastAlert", 0L)
        set(v) { sp.edit().putLong("lastAlert", v).apply() }

    fun hasTasks(key: String = "tasks"): Boolean = sp.contains(key)

    fun loadTasks(key: String = "tasks"): List<TwinTask> = try {
        val a = JSONArray(sp.getString(key, "[]"))
        val list = mutableListOf<TwinTask>()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            list.add(TwinTask(o.getLong("id"), ActivityType.valueOf(o.getString("type")),
                o.getLong("start"), o.getInt("dur"), o.getBoolean("wifi")))
        }
        list
    } catch (_: Throwable) { emptyList() }

    fun saveTasks(list: List<TwinTask>, key: String = "tasks") {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("type", it.type.name)
            .put("start", it.startMs).put("dur", it.durationMin).put("wifi", it.onWifi)) }
        sp.edit().putString(key, a.toString()).apply()
    }

    fun clearTasks(key: String = "tasks") {
        sp.edit().remove(key).apply()
    }
}
