package com.starboyzind.vayutalk.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Low-latency Push-to-Talk (PTT) audio engine + Low-Signal Alert Beep.
 * Uses 16kHz 16-bit Mono PCM for crisp offline voice over Wi-Fi Direct & Bluetooth.
 */
class WalkieAudioEngine {

    companion object {
        private const val SAMPLE_RATE = 16000
        private const val CHANNEL_IN = AudioFormat.CHANNEL_IN_MONO
        private const val CHANNEL_OUT = AudioFormat.CHANNEL_OUT_MONO
        private const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
    }

    private var recordJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var lastBeepTimeMs = 0L

    private val minRecBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_IN, ENCODING)
        .coerceAtLeast(2048)

    private val minPlayBuffer = AudioTrack.getMinBufferSize(SAMPLE_RATE, CHANNEL_OUT, ENCODING)
        .coerceAtLeast(2048)

    @SuppressLint("MissingPermission")
    fun startTransmitting(scope: CoroutineScope, onAudioChunk: suspend (ByteArray) -> Unit) {
        stopTransmitting()
        recordJob = scope.launch(Dispatchers.IO) {
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                CHANNEL_IN,
                ENCODING,
                minRecBuffer
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return@launch
            }
            val buffer = ByteArray(minRecBuffer / 2)
            recorder.startRecording()
            try {
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        onAudioChunk(buffer.copyOf(read))
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                recorder.release()
            }
        }
    }

    fun stopTransmitting() {
        recordJob?.cancel()
        recordJob = null
    }

    fun playIncomingAudio(pcmBytes: ByteArray) {
        if (audioTrack == null) {
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(ENCODING)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(CHANNEL_OUT)
                        .build()
                )
                .setBufferSizeInBytes(minPlayBuffer)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            audioTrack?.play()
        }
        audioTrack?.write(pcmBytes, 0, pcmBytes.size)
    }

    /**
     * Plays a distinct tactical double-beep when signal weakens and voice starts breaking.
     * Throttled to avoid spamming the user.
     */
    fun playLowSignalAlertBeep() {
        val now = System.currentTimeMillis()
        if (now - lastBeepTimeMs < 5000L) return
        lastBeepTimeMs = now

        runCatching {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
        }
    }

    fun release() {
        stopTransmitting()
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
    }
}
