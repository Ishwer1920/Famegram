package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Editorial Cinematic Palette (inspired by matte charcoal, warm stone, translucent glass, and restrained luminous rings)
val BrandCoral = Color(0xFFFF4D6D)
val BrandLiveRed = Color(0xFFFF3B30)
val BrandMagenta = Color(0xFFE1306C)
val BrandViolet = Color(0xFF8B5CF6)
val BrandRoyalPurple = Color(0xFF6D28D9)
val BrandAmber = Color(0xFFF5C97B)
val BrandAmberDeep = Color(0xFFE59866)
val BrandGold = Color(0xFFFFD88A)
val BrandVerifiedBlue = Color(0xFF38BDF8)
val BrandEmerald = Color(0xFF10B981)
val BrandCoinGold = Color(0xFFF59E0B)
val ChatSentCoral = Color(0xFFE84A5F)

// Matte Charcoal & Warm Obsidian Dark Surfaces (primary visual system)
val DarkBackground = Color(0xFF0A0A0C)
val DarkSurface = Color(0xFF131317)
val DarkSurfaceVariant = Color(0xFF1B1B21)
val DarkSurfaceHigh = Color(0xFF25252E)
val DarkOnSurface = Color(0xFFF5F4F0)
val DarkOnSurfaceMuted = Color(0xFF9C9AA6)
val DarkOutline = Color(0xFF2E2E38)

// Translucent Glass Tokens
val GlassPanelDark = Color(0xB818181F)
val GlassPanelElevated = Color(0xCC22222B)
val GlassBorderDark = Color(0x26FFFFFF)
val GlassPillDark = Color(0xAA16161C)

// Crisp Editorial Light Palette
val LightBackground = Color(0xFFF8F7F4)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF1F0EC)
val LightSurfaceHigh = Color(0xFFE6E4DE)
val LightOnSurface = Color(0xFF131317)
val LightOnSurfaceMuted = Color(0xFF64626D)
val LightOutline = Color(0xFFDCDAD2)

val StoryRingGradient = Brush.linearGradient(
    colors = listOf(BrandGold, BrandAmberDeep, BrandCoral, BrandViolet)
)

// Reference-inspired luminous Cred / Progress Ring gradient (warm sand-gold -> peach -> soft violet)
val CredRingGradient = Brush.sweepGradient(
    colors = listOf(
        Color(0xFF8B5CF6),
        Color(0xFFEC4899),
        Color(0xFFF59E0B),
        Color(0xFFFDE68A),
        Color(0xFF8B5CF6)
    )
)

val CreateOrbGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFFE5A3), Color(0xFFF5B762), Color(0xFFE8845C))
)

val PremiumLuxuryGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF3B1D7A), Color(0xFF7C3AED), Color(0xFFD97706), Color(0xFFFFD88A))
)

val PremiumGoldGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFFE5A3), Color(0xFFF5B762), Color(0xFFD97706))
)

val VerifiedGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF38BDF8), Color(0xFF2563EB))
)

val GoldEmpireGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFFD88A), Color(0xFFE59866), Color(0xFFFF4D6D))
)

fun profileThemeGradient(themeKey: String): Brush {
    return when (themeKey) {
        "MIDNIGHT" -> Brush.linearGradient(listOf(Color(0xFF181826), Color(0xFF312E81), Color(0xFF581C87)))
        "ROSE" -> Brush.linearGradient(listOf(Color(0xFF4C0519), Color(0xFFBE123C), Color(0xFFFB7185)))
        "EMERALD" -> Brush.linearGradient(listOf(Color(0xFF022C22), Color(0xFF059669), Color(0xFF34D399)))
        "GOLD" -> Brush.linearGradient(listOf(Color(0xFF451A03), Color(0xFFB45309), Color(0xFFF5C97B)))
        else -> Brush.linearGradient(listOf(Color(0xFF1F1D2B), Color(0xFF3A2D46), Color(0xFF6B4E3D)))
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
