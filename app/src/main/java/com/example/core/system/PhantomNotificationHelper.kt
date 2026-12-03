package com.example.core.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R

object PhantomNotificationHelper {

    const val CHANNEL_SECURITY = "phantom_security_alerts"
    const val CHANNEL_AUTOMATION = "phantom_automation"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val securityChannel = NotificationChannel(
            CHANNEL_SECURITY,
            "Security & Call Shield Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Local alerts for blocked calls, security unlocks, and integrity events"
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        val autoChannel = NotificationChannel(
            CHANNEL_AUTOMATION,
            "Focus & Automation",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Scheduled Study, Sleep, Work, and Auto Silent status"
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        nm.createNotificationChannel(securityChannel)
        nm.createNotificationChannel(autoChannel)
    }

    fun postLocalAlert(context: Context, title: String, body: String, channelId: String = CHANNEL_SECURITY) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % 100_000).toInt(), notification)
    }
}
