package com.grama.waste.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.grama.waste.R

object NotificationHelper {
    private const val ChannelId = "arrival_alerts"
    private const val AppChannelId = "gram_waste_updates"
    private const val ArrivalNotificationId = 1001

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java)
        val arrivalChannel = NotificationChannel(
            ChannelId,
            "Arrival alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Waste collection vehicle proximity alerts"
        }
        val appChannel = NotificationChannel(
            AppChannelId,
            "Gram Waste Tracker updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Complaint, worker assignment, and admin action updates"
        }
        manager.createNotificationChannel(arrivalChannel)
        manager.createNotificationChannel(appChannel)
    }

    fun sendArrivalAlert(context: Context, minutes: Int, distanceMeters: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permission != PackageManager.PERMISSION_GRANTED) return
        }

        val text = "The tractor is about $distanceMeters m away and may arrive in $minutes minutes."
        val notification = NotificationCompat.Builder(context, ChannelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("KacharaGaadi nearby")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(ArrivalNotificationId, notification)
    }

    fun sendAppNotification(context: Context, title: String, text: String, notificationId: Int = title.hashCode()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permission != PackageManager.PERMISSION_GRANTED) return
        }

        val notification = NotificationCompat.Builder(context, AppChannelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
