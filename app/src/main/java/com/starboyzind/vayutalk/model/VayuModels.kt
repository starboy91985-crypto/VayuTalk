package com.starboyzind.vayutalk.model

enum class TransportMode(val label: String) {
    WIFI_DIRECT("Wi-Fi Direct (High Speed)"),
    BLUETOOTH("Bluetooth (Fallback)"),
    DISCONNECTED("Offline")
}

enum class ConnectionStatus(val label: String) {
    IDLE("Standby — Ready to Pair"),
    SEARCHING("Scanning for Private Line..."),
    HANDSHAKING("Verifying E2EE Passcode..."),
    CONNECTED("Encrypted Link Active"),
    RECONNECTING("Signal Weak — Switching Transport...")
}

enum class PacketType(val code: Byte) {
    HANDSHAKE(0x01),
    AUDIO_PTT(0x02),
    TEXT_CHAT(0x03),
    MEDIA_FILE(0x04),
    CALL_STATUS(0x05),
    KEEPALIVE_PING(0x06);

    companion object {
        fun fromCode(code: Byte): PacketType? = entries.find { it.code == code }
    }
}

enum class MediaKind {
    PHOTO,
    VIDEO,
    DOCUMENT,
    VOICE_NOTE
}

data class ChatMessage(
    val id: String,
    val senderLabel: String,
    val isFromMe: Boolean,
    val text: String? = null,
    val mediaKind: MediaKind? = null,
    val fileName: String? = null,
    val filePath: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)
