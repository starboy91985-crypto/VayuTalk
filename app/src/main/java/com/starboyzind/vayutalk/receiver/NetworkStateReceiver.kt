package com.starboyzind.vayutalk.receiver

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.starboyzind.vayutalk.MainActivity
import com.starboyzind.vayutalk.R
import com.starboyzind.vayutalk.VayuTalkApp

/**
 * Smart Network & Flight Mode Trigger:
 * Detects when mobile network drops completely or Flight Mode is turned ON,
 * and shows a subtle local notification: "No Network detected — Tap to open VayuTalk".
 */
class NetworkStateReceiver : BroadcastReceiver() {

    companion object {
        private const val NOTIFICATION_ID = 2045
    }

    override fun onReceive(context: Context, intent: Intent) {
        val isAirplaneMode = Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.AIRPLANE_MODE_ON,
            0
        ) != 0

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(activeNetwork)
        val hasCellularOrInternet = caps != null && (
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            )

        if (isAirplaneMode || !hasCellularOrInternet) {
            showOfflineNotification(context)
        }
    }

    private fun showOfflineNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, VayuTalkApp.CHANNEL_OFFLINE_ALERT)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("No Network detected — Tap to open VayuTalk")
            .setContentText("Switch to offline 1-to-1 encrypted Walkie-Talkie & Chat.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
