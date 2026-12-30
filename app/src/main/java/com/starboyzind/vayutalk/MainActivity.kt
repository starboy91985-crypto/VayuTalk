package com.starboyzind.vayutalk

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.starboyzind.vayutalk.model.ChatMessage
import com.starboyzind.vayutalk.model.ConnectionStatus
import com.starboyzind.vayutalk.model.MediaKind
import com.starboyzind.vayutalk.model.TransportMode
import com.starboyzind.vayutalk.network.RssiDistanceEstimator
import com.starboyzind.vayutalk.service.VayuTalkService
import com.starboyzind.vayutalk.ui.screens.HomeScreen
import com.starboyzind.vayutalk.ui.screens.PrivacyPolicyScreen
import com.starboyzind.vayutalk.ui.screens.SplashScreen
import com.starboyzind.vayutalk.ui.screens.WalkieChatScreen
import com.starboyzind.vayutalk.ui.theme.VayuTalkTheme
import java.util.UUID

private enum class VayuScreen {
    SPLASH, HOME, WALKIE_CHAT, PRIVACY
}

class MainActivity : ComponentActivity() {

    private var vayuService: VayuTalkService? = null
    private var isBound by mutableStateOf(false)
    private var pendingMediaKind: MediaKind = MediaKind.DOCUMENT
    private val chatMessages = mutableStateListOf<ChatMessage>()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        startAndBindService()
    }

    private val mediaPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri ?: return@registerForActivityResult
        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@registerForActivityResult
        val fileName = resolveFileName(uri)
        vayuService?.connectionManager?.sendMediaFile(pendingMediaKind, fileName, bytes)
        chatMessages.add(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                senderLabel = "Me (Encrypted)",
                isFromMe = true,
                mediaKind = pendingMediaKind,
                fileName = fileName
            )
        )
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as? VayuTalkService.LocalBinder ?: return
            vayuService = localBinder.getService().apply {
                connectionManager.onTextReceived = { text ->
                    chatMessages.add(
                        ChatMessage(
                            id = UUID.randomUUID().toString(),
                            senderLabel = "Peer (E2EE)",
                            isFromMe = false,
                            text = text
                        )
                    )
                }
                connectionManager.onMediaReceived = { kind, fileName, file ->
                    chatMessages.add(
                        ChatMessage(
                            id = UUID.randomUUID().toString(),
                            senderLabel = "Peer (E2EE)",
                            isFromMe = false,
                            mediaKind = kind,
                            fileName = fileName,
                            filePath = file.absolutePath
                        )
                    )
                }
            }
            isBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBound = false
            vayuService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestRequiredPermissions()

        setContent {
            VayuTalkTheme {
                var currentScreen by remember { mutableStateOf(VayuScreen.SPLASH) }
                var activeLineName by remember { mutableStateOf("ALPHA-01") }

                val service = vayuService
                val status by (service?.connectionManager?.connectionStatus?.collectAsState()
                    ?: remember { mutableStateOf(ConnectionStatus.IDLE) })
                val transport by (service?.connectionManager?.transportMode?.collectAsState()
                    ?: remember { mutableStateOf(TransportMode.DISCONNECTED) })
                val signal by (service?.connectionManager?.signalMetrics?.collectAsState()
                    ?: remember { mutableStateOf(RssiDistanceEstimator.evaluate(-52)) })
                val peerBusy by (service?.connectionManager?.peerBusyOnCall?.collectAsState()
                    ?: remember { mutableStateOf(false) })

                when (currentScreen) {
                    VayuScreen.SPLASH -> SplashScreen(
                        onFinished = { currentScreen = VayuScreen.HOME }
                    )

                    VayuScreen.HOME -> HomeScreen(
                        connectionStatus = status,
                        transportMode = transport,
                        signalMetrics = signal,
                        onStartLine = { line, pass ->
                            activeLineName = line
                            service?.connectionManager?.startPrivateLine(line, pass)
                        },
                        onOpenWalkieChat = { currentScreen = VayuScreen.WALKIE_CHAT },
                        onOpenPrivacyPolicy = { currentScreen = VayuScreen.PRIVACY }
                    )

                    VayuScreen.WALKIE_CHAT -> WalkieChatScreen(
                        lineName = activeLineName,
                        transportMode = transport,
                        signalMetrics = signal,
                        peerBusyOnCall = peerBusy,
                        messages = chatMessages,
                        onPttPress = { service?.startPtt() },
                        onPttRelease = { service?.stopPtt() },
                        onSendText = { text ->
                            service?.connectionManager?.sendTextMessage(text)
                            chatMessages.add(
                                ChatMessage(
                                    id = UUID.randomUUID().toString(),
                                    senderLabel = "Me (Encrypted)",
                                    isFromMe = true,
                                    text = text
                                )
                            )
                        },
                        onPickMedia = { kind ->
                            pendingMediaKind = kind
                            val mime = when (kind) {
                                MediaKind.PHOTO -> "image/*"
                                MediaKind.VIDEO -> "video/*"
                                MediaKind.VOICE_NOTE -> "audio/*"
                                MediaKind.DOCUMENT -> "*/*"
                            }
                            mediaPickerLauncher.launch(mime)
                        },
                        onBack = { currentScreen = VayuScreen.HOME }
                    )

                    VayuScreen.PRIVACY -> PrivacyPolicyScreen(
                        onBack = { currentScreen = VayuScreen.HOME }
                    )
                }
            }
        }
    }

    private fun requestRequiredPermissions() {
        val perms = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
            perms.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            perms.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
            perms.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    private fun startAndBindService() {
        val intent = Intent(this, VayuTalkService::class.java)
        ContextCompat.startForegroundService(this, intent)
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun resolveFileName(uri: Uri): String {
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx)
            }
        }
        return "shared_${System.currentTimeMillis()}"
    }

    override fun onDestroy() {
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
        super.onDestroy()
    }
}
