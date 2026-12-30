package com.starboyzind.vayutalk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starboyzind.vayutalk.model.ChatMessage
import com.starboyzind.vayutalk.model.MediaKind
import com.starboyzind.vayutalk.model.TransportMode
import com.starboyzind.vayutalk.network.SignalMetrics
import com.starboyzind.vayutalk.ui.theme.VayuColors

@Composable
fun WalkieChatScreen(
    lineName: String,
    transportMode: TransportMode,
    signalMetrics: SignalMetrics,
    peerBusyOnCall: Boolean,
    messages: List<ChatMessage>,
    onPttPress: () -> Unit,
    onPttRelease: () -> Unit,
    onSendText: (String) -> Unit,
    onPickMedia: (MediaKind) -> Unit,
    onBack: () -> Unit
) {
    var chatInput by remember { mutableStateOf("") }
    var isHoldingPtt by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VayuColors.Background)
            .padding(12.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VayuColors.TextPrimary)
                }
                Column {
                    Text(
                        text = "LINE: $lineName",
                        color = VayuColors.Emerald,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${transportMode.label} • ${signalMetrics.distanceMeters} m",
                        color = VayuColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Busy Call Detection Banner
        if (peerBusyOnCall) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VayuColors.RedAlert.copy(alpha = 0.2f))
                    .border(1.dp, VayuColors.RedAlert, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PhoneInTalk, contentDescription = null, tint = VayuColors.RedAlert)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "User is busy on another call",
                    color = VayuColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Low-Signal Live Chat Fallback Banner
        if (signalMetrics.isWeakSignal) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VayuColors.Amber.copy(alpha = 0.18f))
                    .border(1.dp, VayuColors.Amber, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = "⚠ Weak Signal (${signalMetrics.distanceMeters} m) — Voice may break. Use Live Offline Chat below!",
                    color = VayuColors.Amber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Live Offline Chat & Media Feed
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val align = if (msg.isFromMe) Alignment.End else Alignment.Start
                val bg = if (msg.isFromMe) VayuColors.Emerald.copy(alpha = 0.18f) else VayuColors.Surface
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = align
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .border(1.dp, VayuColors.Border, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = msg.senderLabel,
                            color = VayuColors.Cyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (msg.text != null) {
                            Text(text = msg.text, color = VayuColors.TextPrimary, fontSize = 14.sp)
                        }
                        if (msg.mediaKind != null) {
                            Text(
                                text = "📎 [${msg.mediaKind.name}] ${msg.fileName ?: "Encrypted File"}",
                                color = VayuColors.Emerald,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Tactical Push-to-Talk (PTT) Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(if (isHoldingPtt) VayuColors.Emerald else VayuColors.SurfaceElevated)
                    .border(3.dp, VayuColors.Emerald, CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isHoldingPtt = true
                                onPttPress()
                                tryAwaitRelease()
                                isHoldingPtt = false
                                onPttRelease()
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Hold to Talk",
                        tint = if (isHoldingPtt) VayuColors.Background else VayuColors.Emerald,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = if (isHoldingPtt) "TX..." else "HOLD PTT",
                        color = if (isHoldingPtt) VayuColors.Background else VayuColors.TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Offline Media Sharing Bar + Chat Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onPickMedia(MediaKind.PHOTO) }) {
                Icon(Icons.Default.Image, contentDescription = "Send Photo", tint = VayuColors.Cyan)
            }
            IconButton(onClick = { onPickMedia(MediaKind.VIDEO) }) {
                Icon(Icons.Default.Videocam, contentDescription = "Send Video", tint = VayuColors.Cyan)
            }
            IconButton(onClick = { onPickMedia(MediaKind.DOCUMENT) }) {
                Icon(Icons.Default.AttachFile, contentDescription = "Send File", tint = VayuColors.Cyan)
            }

            OutlinedTextField(
                value = chatInput,
                onValueChange = { chatInput = it },
                placeholder = { Text("Encrypted offline chat...", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VayuColors.Emerald,
                    unfocusedBorderColor = VayuColors.Border,
                    focusedTextColor = VayuColors.TextPrimary,
                    unfocusedTextColor = VayuColors.TextPrimary
                )
            )

            IconButton(
                onClick = {
                    if (chatInput.isNotBlank()) {
                        onSendText(chatInput.trim())
                        chatInput = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = VayuColors.Emerald)
            }
        }
    }
}
