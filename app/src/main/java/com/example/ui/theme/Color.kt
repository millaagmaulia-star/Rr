package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Hi-Fi Audiophile Neon & Obsidian Palette
val HiFiBackground = Color(0xFF090B10)
val HiFiSurface = Color(0xFF111420)
val HiFiSurfaceVariant = Color(0xFF1A1F30)
val HiFiSurfaceElevated = Color(0xFF222940)

val NeonCyan = Color(0xFF00F2FE)
val ElectricBlue = Color(0xFF4FACFE)
val NeonMagenta = Color(0xFFFF007F)
val NeonPurple = Color(0xFF8A2387)
val AmberGold = Color(0xFFFFD200)
val EmeraldGreen = Color(0xFF00F5A0)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val DarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF041018),
    primaryContainer = Color(0xFF003848),
    onPrimaryContainer = Color(0xFFB8F5FF),
    secondary = NeonMagenta,
    onSecondary = Color(0xFF330018),
    secondaryContainer = Color(0xFF5A002C),
    onSecondaryContainer = Color(0xFFFFD9E6),
    tertiary = AmberGold,
    onTertiary = Color(0xFF2B2000),
    background = HiFiBackground,
    onBackground = TextPrimary,
    surface = HiFiSurface,
    onSurface = TextPrimary,
    surfaceVariant = HiFiSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF333D56)
)
