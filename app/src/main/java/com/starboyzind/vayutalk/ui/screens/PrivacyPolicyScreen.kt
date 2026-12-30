package com.starboyzind.vayutalk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starboyzind.vayutalk.ui.theme.VayuColors

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VayuColors.Background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = VayuColors.TextPrimary
                )
            }
            Text(
                text = "Privacy Policy",
                color = VayuColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        PolicyCard(
            title = "1. Zero Data Collection",
            body = "VayuTalk collects ZERO personal data, analytics, telemetry, or crash logs. We do not have servers, cloud databases, or user accounts."
        )
        PolicyCard(
            title = "2. 100% Offline & Local",
            body = "All voice audio, text messages, and media files travel strictly phone-to-phone over local Wi-Fi Direct or Bluetooth. Nothing ever touches the internet."
        )
        PolicyCard(
            title = "3. AES-256-GCM End-to-End Encryption",
            body = "Your Line Name and Passcode derive a 256-bit AES-GCM key locally on your device. Only the paired device with the exact same Line Name and Passcode can decrypt your communication."
        )
        PolicyCard(
            title = "4. Transparent Permissions",
            body = "Microphone is used only while holding Push-to-Talk or recording Voice Notes. Nearby Wi-Fi/Bluetooth permissions are used solely for local 1-to-1 device discovery. Phone State is used only to show 'User is busy on another call' status."
        )

        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = VayuColors.Emerald)
            Text(
                text = "  VayuTalk • Developed by STARBOYZIND",
                color = VayuColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun PolicyCard(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(VayuColors.Surface)
            .border(1.dp, VayuColors.Border, RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            color = VayuColors.Emerald,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            color = VayuColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}
