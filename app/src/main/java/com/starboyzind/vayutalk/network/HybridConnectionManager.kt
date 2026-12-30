package com.starboyzind.vayutalk.network

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.net.wifi.WifiManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import com.starboyzind.vayutalk.crypto.AesGcmCrypto
import com.starboyzind.vayutalk.model.ConnectionStatus
import com.starboyzind.vayutalk.model.MediaKind
import com.starboyzind.vayutalk.model.PacketType
import com.starboyzind.vayutalk.model.TransportMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.util.UUID
import javax.crypto.SecretKey

/**
 * Hybrid Wi-Fi Direct + Bluetooth Connection Manager with AES-256-GCM E2EE
 * and RSSI-based live distance estimation.
 */
class HybridConnectionManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val WIFI_PORT = 8988
        private val BT_UUID: UUID = UUID.fromString("fa87c0d0-afac-11de-8a39-0800200c9a66")
        private const val BT_SERVICE_NAME = "VayuTalk_E2EE_Link"
    }

    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val wifiP2pManager = context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private val bluetoothAdapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private var p2pChannel: WifiP2pManager.Channel? = null
    private var secretKey: SecretKey? = null
    private var expectedFingerprint: String = ""

    private var activeInput: DataInputStream? = null
    private var activeOutput: DataOutputStream? = null
    private var wifiSocket: Socket? = null
    private var wifiServerSocket: ServerSocket? = null
    private var btSocket: BluetoothSocket? = null
    private var btServerSocket: BluetoothServerSocket? = null

    private var readerJob: Job? = null
    private var rssiMonitorJob: Job? = null

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.IDLE)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _transportMode = MutableStateFlow(TransportMode.DISCONNECTED)
    val transportMode: StateFlow<TransportMode> = _transportMode.asStateFlow()

    private val _signalMetrics = MutableStateFlow(RssiDistanceEstimator.evaluate(-52))
    val signalMetrics: StateFlow<SignalMetrics> = _signalMetrics.asStateFlow()

    private val _peerBusyOnCall = MutableStateFlow(false)
    val peerBusyOnCall: StateFlow<Boolean> = _peerBusyOnCall.asStateFlow()

    var onAudioReceived: ((ByteArray) -> Unit)? = null
    var onTextReceived: ((String) -> Unit)? = null
    var onMediaReceived: ((MediaKind, String, File) -> Unit)? = null
    var onWeakSignalDetected: (() -> Unit)? = null

    @SuppressLint("MissingPermission")
    fun startPrivateLine(lineName: String, passcode: String) {
        disconnect()
        secretKey = AesGcmCrypto.deriveKey(lineName, passcode)
        expectedFingerprint = AesGcmCrypto.lineFingerprint(lineName, passcode)
        _connectionStatus.value = ConnectionStatus.SEARCHING

        p2pChannel = wifiP2pManager?.initialize(context, context.mainLooper, null)
        wifiP2pManager?.discoverPeers(p2pChannel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                // Peers will be delivered via BroadcastReceiver / WifiP2pManager
            }

            override fun onFailure(reason: Int) {
                // Automatically fall back to Bluetooth if Wi-Fi Direct is unavailable
                startBluetoothFallbackServer()
            }
        })

        startRssiMonitor()
    }

    @SuppressLint("MissingPermission")
    fun connectToP2pDevice(device: WifiP2pDevice) {
        val channel = p2pChannel ?: return
        val config = WifiP2pConfig().apply {
            deviceAddress = device.deviceAddress
        }
        _connectionStatus.value = ConnectionStatus.HANDSHAKING
        wifiP2pManager?.connect(channel, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {}
            override fun onFailure(reason: Int) {
                startBluetoothFallbackServer()
            }
        })
    }

    fun onP2pConnectionInfoAvailable(info: WifiP2pInfo) {
        if (!info.groupFormed) return
        scope.launch(Dispatchers.IO) {
            try {
                if (info.isGroupOwner) {
                    wifiServerSocket = ServerSocket(WIFI_PORT)
                    val client = wifiServerSocket?.accept() ?: return@launch
                    attachSocketStreams(
                        DataInputStream(client.getInputStream()),
                        DataOutputStream(client.getOutputStream()),
                        TransportMode.WIFI_DIRECT
                    )
                    wifiSocket = client
                } else {
                    val hostAddress = info.groupOwnerAddress?.hostAddress ?: return@launch
                    val socket = Socket()
                    socket.connect(InetSocketAddress(hostAddress, WIFI_PORT), 5000)
                    attachSocketStreams(
                        DataInputStream(socket.getInputStream()),
                        DataOutputStream(socket.getOutputStream()),
                        TransportMode.WIFI_DIRECT
                    )
                    wifiSocket = socket
                }
            } catch (_: Exception) {
                startBluetoothFallbackServer()
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startBluetoothFallbackServer() {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return

        _connectionStatus.value = ConnectionStatus.RECONNECTING
        scope.launch(Dispatchers.IO) {
            try {
                btServerSocket = adapter.listenUsingRfcommWithServiceRecord(BT_SERVICE_NAME, BT_UUID)
                val socket = btServerSocket?.accept() ?: return@launch
                btSocket = socket
                attachSocketStreams(
                    DataInputStream(socket.inputStream),
                    DataOutputStream(socket.outputStream),
                    TransportMode.BLUETOOTH
                )
            } catch (_: Exception) {
                _connectionStatus.value = ConnectionStatus.IDLE
                _transportMode.value = TransportMode.DISCONNECTED
            }
        }
    }

    private fun attachSocketStreams(
        input: DataInputStream,
        output: DataOutputStream,
        mode: TransportMode
    ) {
        activeInput = input
        activeOutput = output
        _transportMode.value = mode
        _connectionStatus.value = ConnectionStatus.HANDSHAKING

        // Send encrypted handshake fingerprint
        sendEncryptedPacket(PacketType.HANDSHAKE, expectedFingerprint.toByteArray(Charsets.UTF_8))

        readerJob?.cancel()
        readerJob = scope.launch(Dispatchers.IO) {
            val key = secretKey ?: return@launch
            try {
                while (isActive) {
                    val typeCode = input.readByte()
                    val length = input.readInt()
                    if (length <= 0 || length > 50 * 1024 * 1024) break
                    val encrypted = ByteArray(length)
                    input.readFully(encrypted)

                    val plain = runCatching { AesGcmCrypto.decrypt(encrypted, key) }.getOrNull()
                    if (plain == null) {
                        // Wrong passcode or tampered packet: strict 1-to-1 rejection
                        disconnect()
                        break
                    }

                    when (PacketType.fromCode(typeCode)) {
                        PacketType.HANDSHAKE -> {
                            val remoteFp = String(plain, Charsets.UTF_8)
                            if (remoteFp == expectedFingerprint) {
                                _connectionStatus.value = ConnectionStatus.CONNECTED
                            } else {
                                disconnect()
                                break
                            }
                        }
                        PacketType.AUDIO_PTT -> onAudioReceived?.invoke(plain)
                        PacketType.TEXT_CHAT -> onTextReceived?.invoke(String(plain, Charsets.UTF_8))
                        PacketType.CALL_STATUS -> {
                            _peerBusyOnCall.value = plain.firstOrNull() == 1.toByte()
                        }
                        PacketType.MEDIA_FILE -> handleIncomingMedia(plain)
                        PacketType.KEEPALIVE_PING, null -> Unit
                    }
                }
            } catch (_: Exception) {
                if (_transportMode.value == TransportMode.WIFI_DIRECT) {
                    startBluetoothFallbackServer()
                } else {
                    _connectionStatus.value = ConnectionStatus.IDLE
                    _transportMode.value = TransportMode.DISCONNECTED
                }
            }
        }
    }

    private fun handleIncomingMedia(plain: ByteArray) {
        val buf = ByteBuffer.wrap(plain)
        val kindOrdinal = buf.int
        val nameLen = buf.int
        val nameBytes = ByteArray(nameLen)
        buf.get(nameBytes)
        val fileName = String(nameBytes, Charsets.UTF_8)
        val fileBytes = ByteArray(buf.remaining())
        buf.get(fileBytes)

        val dir = File(context.filesDir, "received_media").apply { mkdirs() }
        val outFile = File(dir, "${System.currentTimeMillis()}_$fileName")
        outFile.writeBytes(fileBytes)

        val kind = MediaKind.entries.getOrElse(kindOrdinal) { MediaKind.DOCUMENT }
        onMediaReceived?.invoke(kind, fileName, outFile)
    }

    fun sendAudioChunk(pcmBytes: ByteArray) {
        sendEncryptedPacket(PacketType.AUDIO_PTT, pcmBytes)
    }

    fun sendTextMessage(text: String) {
        sendEncryptedPacket(PacketType.TEXT_CHAT, text.toByteArray(Charsets.UTF_8))
    }

    fun sendCallStatus(isBusy: Boolean) {
        sendEncryptedPacket(PacketType.CALL_STATUS, byteArrayOf(if (isBusy) 1 else 0))
    }

    fun sendMediaFile(kind: MediaKind, fileName: String, bytes: ByteArray) {
        val nameBytes = fileName.toByteArray(Charsets.UTF_8)
        val payload = ByteBuffer.allocate(8 + nameBytes.size + bytes.size)
            .putInt(kind.ordinal)
            .putInt(nameBytes.size)
            .put(nameBytes)
            .put(bytes)
            .array()
        sendEncryptedPacket(PacketType.MEDIA_FILE, payload)
    }

    private fun sendEncryptedPacket(type: PacketType, plainBytes: ByteArray) {
        val output = activeOutput ?: return
        val key = secretKey ?: return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val encrypted = AesGcmCrypto.encrypt(plainBytes, key)
                synchronized(output) {
                    output.writeByte(type.code.toInt())
                    output.writeInt(encrypted.size)
                    output.write(encrypted)
                    output.flush()
                }
            }
        }
    }

    private fun startRssiMonitor() {
        rssiMonitorJob?.cancel()
        rssiMonitorJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                @Suppress("DEPRECATION")
                val rssi = wifiManager.connectionInfo?.rssi ?: -60
                val metrics = RssiDistanceEstimator.evaluate(rssi)
                _signalMetrics.value = metrics

                if (metrics.isWeakSignal) {
                    onWeakSignalDetected?.invoke()
                    if (_transportMode.value == TransportMode.WIFI_DIRECT && metrics.isCriticalDrop) {
                        startBluetoothFallbackServer()
                    }
                }
                delay(2000L)
            }
        }
    }

    fun disconnect() {
        readerJob?.cancel()
        rssiMonitorJob?.cancel()
        runCatching { activeInput?.close() }
        runCatching { activeOutput?.close() }
        runCatching { wifiSocket?.close() }
        runCatching { wifiServerSocket?.close() }
        runCatching { btSocket?.close() }
        runCatching { btServerSocket?.close() }
        activeInput = null
        activeOutput = null
        _connectionStatus.value = ConnectionStatus.IDLE
        _transportMode.value = TransportMode.DISCONNECTED
        _peerBusyOnCall.value = false
    }
}
