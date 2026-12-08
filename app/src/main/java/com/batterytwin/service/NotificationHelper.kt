package com.batterytwin.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.batterytwin.MainActivity
import com.batterytwin.domain.twin.SimResult
import java.text.SimpleDateFormat
import java.util.*

class NotificationHelper(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "warning_channel"
        private const val NOTIF_ID = 2
    }

    private val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Battery Warnings",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when you might not reach your next charge"
            }
            nm.createNotificationChannel(ch)
        }
    }

    fun showWarning(res: SimResult) {
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val time = res.failTimeMs?.let { "around ${fmt.format(Date(it))}" } ?: "soon"
        
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("Battery Alert")
            .setContentText("You might not make it! Estimated shutdown $time.")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIF_ID, n)
    }
}
