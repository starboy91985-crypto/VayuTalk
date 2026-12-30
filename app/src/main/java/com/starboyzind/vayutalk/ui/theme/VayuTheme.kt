package com.starboyzind.vayutalk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object VayuColors {
    val Background = Color(0xFF0A0E14)
    val Surface = Color(0xFF121923)
    val SurfaceElevated = Color(0xFF1B2432)
    val Emerald = Color(0xFF00E5A3)
    val Cyan = Color(0xFF38BDF8)
    val Amber = Color(0xFFF59E0B)
    val RedAlert = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val Border = Color(0xFF263345)
}

private val TacticalColorScheme = darkColorScheme(
    primary = VayuColors.Emerald,
    onPrimary = VayuColors.Background,
    secondary = VayuColors.Cyan,
    onSecondary = VayuColors.Background,
    background = VayuColors.Background,
    onBackground = VayuColors.TextPrimary,
    surface = VayuColors.Surface,
    onSurface = VayuColors.TextPrimary,
    error = VayuColors.RedAlert
)

@Composable
fun VayuTalkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TacticalColorScheme,
        content = content
    )
}
