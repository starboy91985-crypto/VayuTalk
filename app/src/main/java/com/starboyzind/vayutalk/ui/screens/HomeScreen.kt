package com.starboyzind.vayutalk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starboyzind.vayutalk.model.ConnectionStatus
import com.starboyzind.vayutalk.model.TransportMode
import com.starboyzind.vayutalk.network.SignalMetrics
import com.starboyzind.vayutalk.ui.theme.VayuColors

@Composable
fun HomeScreen(
    connectionStatus: ConnectionStatus,
    transportMode: TransportMode,
    signalMetrics: SignalMetrics,
    onStartLine: (lineName: String, passcode: String) -> Unit,
    onOpenWalkieChat: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    var lineName by remember { mutableStateOf("") }
    var passcode by remember { mutableStateOf("") }
    var showGuideModal by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VayuColors.Background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "VAYUTALK",
                    color = VayuColors.Emerald,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Offline 1-to-1 Tactical Comms",
                    color = VayuColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Row {
                IconButton(onClick = { showGuideModal = true }) {
                    Icon(Icons.Default.HelpOutline, contentDescription = "How to Use", tint = VayuColors.Cyan)
                }
                IconButton(onClick = onOpenPrivacyPolicy) {
                    Icon(Icons.Default.PrivacyTip, contentDescription = "Privacy Policy", tint = VayuColors.TextSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Connection & Live Distance Meter Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(VayuColors.Surface)
                .border(1.dp, VayuColors.Border, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.SignalCellularAlt,
                        contentDescription = null,
                        tint = if (signalMetrics.isWeakSignal) VayuColors.Amber else VayuColors.Emerald
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = connectionStatus.label,
                        color = VayuColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${signalMetrics.distanceMeters} m",
                    color = if (signalMetrics.isWeakSignal) VayuColors.Amber else VayuColors.Cyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Transport: ${transportMode.label}",
                color = VayuColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { signalMetrics.strengthPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = when {
                    signalMetrics.isCriticalDrop -> VayuColors.RedAlert
                    signalMetrics.isWeakSignal -> VayuColors.Amber
                    else -> VayuColors.Emerald
                },
                trackColor = VayuColors.SurfaceElevated
            )

            if (signalMetrics.isWeakSignal) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "⚠ Weak Signal (${signalMetrics.rssiDbm} dBm) — Auto-switching to Bluetooth / Live Chat recommended",
                    color = VayuColors.Amber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Create / Join Private Line Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(VayuColors.Surface)
                .border(1.dp, VayuColors.Border, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = VayuColors.Emerald)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Create / Join Private Line",
                    color = VayuColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Strict 1-to-1 pairing. Both devices must enter the exact same Line Name & Passcode.",
                color = VayuColors.TextSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = lineName,
                onValueChange = { lineName = it },
                label = { Text("Line Name (e.g. ALPHA-01)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VayuColors.Emerald,
                    unfocusedBorderColor = VayuColors.Border,
                    focusedTextColor = VayuColors.TextPrimary,
                    unfocusedTextColor = VayuColors.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = passcode,
                onValueChange = { passcode = it },
                label = { Text("Secret Passcode (AES-256 Key)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VayuColors.Emerald,
                    unfocusedBorderColor = VayuColors.Border,
                    focusedTextColor = VayuColors.TextPrimary,
                    unfocusedTextColor = VayuColors.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (lineName.isNotBlank() && passcode.isNotBlank()) {
                        onStartLine(lineName.trim(), passcode.trim())
                        onOpenWalkieChat()
                    }
                },
                enabled = lineName.isNotBlank() && passcode.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VayuColors.Emerald,
                    contentColor = VayuColors.Background
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Radio, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("CONNECT PRIVATE LINE", fontWeight = FontWeight.ExtraBold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { showGuideModal = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("How to Use (Step-by-Step Guide)", color = VayuColors.Cyan)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // About & Footer (STARBOYZIND Credit)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(VayuColors.SurfaceElevated)
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "About VayuTalk v1.0",
                    color = VayuColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Crafted by STARBOYZIND • 100% Offline • AES-256-GCM",
                    color = VayuColors.Emerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showGuideModal) {
        AlertDialog(
            onDismissRequest = { showGuideModal = false },
            containerColor = VayuColors.Surface,
            title = {
                Text("How to Use VayuTalk", color = VayuColors.Emerald, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Enter the exact same Line Name & Passcode on both phones.", color = VayuColors.TextPrimary, fontSize = 13.sp)
                    Text("2. Tap CONNECT PRIVATE LINE. Wi-Fi Direct pairs automatically (with Bluetooth fallback).", color = VayuColors.TextPrimary, fontSize = 13.sp)
                    Text("3. Hold the PTT button to talk, or use Live Offline Chat & Media Sharing.", color = VayuColors.TextPrimary, fontSize = 13.sp)
                    Text("4. If you hear a low-signal beep, switch to Live Chat for weak-signal reliability.", color = VayuColors.TextPrimary, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuideModal = false }) {
                    Text("GOT IT", color = VayuColors.Emerald, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
