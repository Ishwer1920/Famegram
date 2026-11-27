package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Brand Signature Creator Palette — Coral Rose, Vivid Magenta, Sunset Amber
val BrandCoral = Color(0xFFFF3E6C)
val BrandMagenta = Color(0xFFE1306C)
val BrandViolet = Color(0xFF8A3AB9)
val BrandAmber = Color(0xFFFF9A3C)
val BrandGold = Color(0xFFFFC847)
val BrandVerifiedBlue = Color(0xFF1DA1F2)
val BrandEmerald = Color(0xFF10B981)
val BrandCoinGold = Color(0xFFF59E0B)

// Obsidian Luxury Dark Palette
val DarkBackground = Color(0xFF0A0A0F)
val DarkSurface = Color(0xFF12121A)
val DarkSurfaceVariant = Color(0xFF1B1B27)
val DarkSurfaceHigh = Color(0xFF242436)
val DarkOnSurface = Color(0xFFF6F6FA)
val DarkOnSurfaceMuted = Color(0xFF9C9CB4)
val DarkOutline = Color(0xFF2C2C3F)

// Crisp Editorial Light Palette
val LightBackground = Color(0xFFFAFAFD)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF1F1F7)
val LightSurfaceHigh = Color(0xFFE7E7F1)
val LightOnSurface = Color(0xFF12121A)
val LightOnSurfaceMuted = Color(0xFF606075)
val LightOutline = Color(0xFFDCDCE8)

val StoryRingGradient = Brush.linearGradient(
    colors = listOf(BrandAmber, BrandCoral, BrandMagenta, BrandViolet)
)

val VerifiedGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF38BDF8), Color(0xFF2563EB))
)

val GoldEmpireGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFFD54F), Color(0xFFFF9800), Color(0xFFFF3E6C))
)

fun profileThemeGradient(themeKey: String): Brush {
    return when (themeKey) {
        "MIDNIGHT" -> Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF701A75)))
        "ROSE" -> Brush.linearGradient(listOf(Color(0xFF9D174D), Color(0xFFE11D48), Color(0xFFFB7185)))
        "EMERALD" -> Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF34D399)))
        "GOLD" -> Brush.linearGradient(listOf(Color(0xFF78350F), Color(0xFFD97706), Color(0xFFFBBF24)))
        else -> Brush.linearGradient(listOf(BrandViolet, BrandMagenta, BrandAmber))
    }
}

fun parseHexColor(hex: String, fallback: Color = BrandMagenta): Color {
    return try {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
