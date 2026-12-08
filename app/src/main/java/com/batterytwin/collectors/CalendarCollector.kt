package com.batterytwin.collectors

import android.content.Context
import android.provider.CalendarContract
import com.batterytwin.domain.twin.ActivityType
import com.batterytwin.domain.twin.TwinTask

class CalendarCollector(private val context: Context) {

    fun getEvents(lookaheadHours: Int = 24): List<TwinTask> {
        val tasks = mutableListOf<TwinTask>()
        val now = System.currentTimeMillis()
        val end = now + lookaheadHours * 3600_000L

        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END
        )

        try {
            val cursor = CalendarContract.Instances.query(
                context.contentResolver, projection, now, end
            )
            cursor?.use {
                val titleIdx = it.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = it.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = it.getColumnIndex(CalendarContract.Instances.END)

                while (it.moveToNext()) {
                    val title = it.getString(titleIdx).lowercase()
                    val begin = it.getLong(beginIdx)
                    val stop = it.getLong(endIdx)
                    val durationMin = ((stop - begin) / 60_000).toInt()

                    val type = when {
                        title.contains("meet") || title.contains("call") || title.contains("zoom") -> ActivityType.VIDEO_CALL
                        title.contains("game") || title.contains("play") -> ActivityType.GAMING
                        title.contains("travel") || title.contains("drive") || title.contains("flight") -> ActivityType.NAVIGATION
                        title.contains("movie") || title.contains("watch") || title.contains("stream") -> ActivityType.STREAMING
                        title.contains("photo") || title.contains("video") || title.contains("shoot") -> ActivityType.CAMERA
                        else -> null
                    }

                    if (type != null && durationMin > 0) {
                        tasks.add(TwinTask(System.nanoTime(), type, begin, durationMin, false))
                    }
                }
            }
        } catch (_: SecurityException) { }

        return tasks
    }
}
