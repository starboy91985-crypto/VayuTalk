package com.starboyzind.vayutalk.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Binder
import android.os.IBinder
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import com.starboyzind.vayutalk.MainActivity
import com.starboyzind.vayutalk.R
import com.starboyzind.vayutalk.VayuTalkApp
import com.starboyzind.vayutalk.audio.WalkieAudioEngine
import com.starboyzind.vayutalk.network.HybridConnectionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Persistent Quick-Access & PTT Foreground Service.
 * Keeps the encrypted 1-to-1 link alive, monitors Busy Call state via TelephonyManager/AudioManager,
 * and provides a one-tap notification bar widget.
 */
class VayuTalkService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 1001
        const val ACTION_TOGGLE_PTT = "com.starboyzind.vayutalk.ACTION_TOGGLE_PTT"
    }

    inner class LocalBinder : Binder() {
        fun getService(): VayuTalkService = this@VayuTalkService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    lateinit var connectionManager: HybridConnectionManager
        private set
    lateinit var audioEngine: WalkieAudioEngine
        private set

    private var isPttActive = false

    override fun onCreate() {
        super.onCreate()
        audioEngine = WalkieAudioEngine()
        connectionManager = HybridConnectionManager(this, serviceScope)

        connectionManager.onAudioReceived = { pcm ->
            audioEngine.playIncomingAudio(pcm)
        }
        connectionManager.onWeakSignalDetected = {
            audioEngine.playLowSignalAlertBeep()
        }

        startForeground(NOTIFICATION_ID, buildNotification("Standby — Offline Walkie-Talkie Ready"))
        startCallStateMonitor()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TOGGLE_PTT) {
            if (isPttActive) stopPtt() else startPtt()
        }
        return START_STICKY
    }

    fun startPtt() {
        if (isPttActive) return
        isPttActive = true
        audioEngine.startTransmitting(serviceScope) { chunk ->
            connectionManager.sendAudioChunk(chunk)
        }
        updateNotification("Transmitting Voice (PTT Active)")
    }

    fun stopPtt() {
        if (!isPttActive) return
        isPttActive = false
        audioEngine.stopTransmitting()
        updateNotification("Encrypted Link Active — Tap to open")
    }

    private fun startCallStateMonitor() {
        val telephony = getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        serviceScope.launch(Dispatchers.Default) {
            var lastBusy = false
            while (isActive) {
                @Suppress("DEPRECATION")
                val inPhoneCall = telephony?.callState == TelephonyManager.CALL_STATE_OFFHOOK ||
                    audioManager.mode == AudioManager.MODE_IN_CALL
                if (inPhoneCall != lastBusy) {
                    lastBusy = inPhoneCall
                    connectionManager.sendCallStatus(inPhoneCall)
                }
                delay(2000L)
            }
        }
    }

    private fun updateNotification(statusText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(statusText))
    }

    private fun buildNotification(statusText: String) = run {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pttIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, VayuTalkService::class.java).apply { action = ACTION_TOGGLE_PTT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        NotificationCompat.Builder(this, VayuTalkApp.CHANNEL_ACTIVE_LINK)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("VayuTalk • STARBOYZIND")
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(
                android.R.drawable.ic_btn_speak_now,
                if (isPttActive) "Stop PTT" else "Quick PTT",
                pttIntent
            )
            .build()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        connectionManager.disconnect()
        audioEngine.release()
        serviceScope.cancel()
        super.onDestroy()
    }
}
