package com.dybe.autoskip.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

object NotificationUtils {
    private const val CHANNEL_ID = "auto_skip_service_channel"
    private const val CHANNEL_NAME = "AutoSkip Service"

    fun createNotification(context: Context): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("AutoSkip is Running")
            .setContentText("Monitoring for skip buttons...")
            .setSmallIcon(android.R.drawable.ic_menu_info_details) // Use a better icon later
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}