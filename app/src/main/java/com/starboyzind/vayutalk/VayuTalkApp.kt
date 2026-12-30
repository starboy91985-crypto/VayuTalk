package com.starboyzind.vayutalk

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class VayuTalkApp : Application() {

    companion object {
        const val CHANNEL_ACTIVE_LINK = "vayutalk_active_link"
        const val CHANNEL_OFFLINE_ALERT = "vayutalk_offline_alert"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val activeChannel = NotificationChannel(
                CHANNEL_ACTIVE_LINK,
                "VayuTalk Active Link",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent quick-access control for active Walkie-Talkie link"
                setShowBadge(false)
            }

            val alertChannel = NotificationChannel(
                CHANNEL_OFFLINE_ALERT,
                "Offline & Flight Mode Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies when mobile network drops or Flight Mode is enabled"
            }

            manager.createNotificationChannel(activeChannel)
            manager.createNotificationChannel(alertChannel)
        }
    }
}
