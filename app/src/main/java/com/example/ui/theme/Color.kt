package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Final UI Direction — Warm Copper / Terracotta Editorial Palette
val BrandCopper = Color(0xFFD9733F)
val BrandCopperDark = Color(0xFFB85A2C)
val BrandCopperSoft = Color(0xFFE89262)
val BrandCopperGlow = Color(0xFFF4B183)
val BrandTerracotta = Color(0xFFC9683A)

// Preserved semantic brand tokens harmonized to the warm copper/editorial system
val BrandCoral = Color(0xFFD9733F)
val BrandLiveRed = Color(0xFFFF3B30)
val BrandMagenta = Color(0xFFC9683A)
val BrandViolet = Color(0xFF9C7CF4)
val BrandRoyalPurple = Color(0xFF6D4C9E)
val BrandAmber = Color(0xFFF2C27B)
val BrandAmberDeep = Color(0xFFD9733F)
val BrandGold = Color(0xFFF6D28B)
val BrandVerifiedBlue = Color(0xFF38BDF8)
val BrandEmerald = Color(0xFF22C55E)
val BrandCoinGold = Color(0xFFF5A623)
val ChatSentCoral = Color(0xFFC9683A)

// Convenience aliases for upgraded social/wallet/communities screens
val FameAmber = BrandAmber
val FameAmberSoft = BrandCopperSoft
val FameEmerald = BrandEmerald
val FameGold = BrandGold
val FameRose = BrandCoral

// Deep Matte Charcoal Dark Surfaces (Final UI Direction primary visual system)
val DarkBackground = Color(0xFF0B0A0C)
val DarkSurface = Color(0xFF141316)
val DarkSurfaceVariant = Color(0xFF1C1A1F)
val DarkSurfaceHigh = Color(0xFF26232A)
val DarkOnSurface = Color(0xFFF6F1EA)
val DarkOnSurfaceMuted = Color(0xFFA79F98)
val DarkOutline = Color(0xFF302C34)

// Translucent Glass Tokens
val GlassPanelDark = Color(0xC217151A)
val GlassPanelElevated = Color(0xD4211E25)
val GlassBorderDark = Color(0x28F6F1EA)
val GlassPillDark = Color(0xB818161B)

// Warm Editorial Light Palette
val LightBackground = Color(0xFFFAF6F1)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF3ECE4)
val LightSurfaceHigh = Color(0xFFE9DFD3)
val LightOnSurface = Color(0xFF1A1614)
val LightOnSurfaceMuted = Color(0xFF6F645B)
val LightOutline = Color(0xFFDFD3C6)

val CopperPrimaryGradient = Brush.linearGradient(
    colors = listOf(BrandCopperSoft, BrandCopper, BrandCopperDark)
)

val StoryRingGradient = Brush.linearGradient(
    colors = listOf(BrandGold, BrandCopperSoft, BrandCopper, Color(0xFFD84A6A))
)

// Luminous Cred / Progress Ring gradient (warm copper-gold -> amber -> soft violet)
val CredRingGradient = Brush.sweepGradient(
    colors = listOf(
        BrandCopper,
        BrandGold,
        BrandCopperSoft,
        BrandViolet,
        BrandCopper
    )
)

val CreateOrbGradient = Brush.linearGradient(
    colors = listOf(BrandCopperGlow, BrandCopper, BrandCopperDark)
)

val PremiumLuxuryGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF2B1B15), Color(0xFF7A3B1E), BrandCopper, BrandGold)
)

val PremiumGoldGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFFE6B3), BrandCopperSoft, BrandCopper)
)

val VerifiedGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF38BDF8), Color(0xFF2563EB))
)

val GoldEmpireGradient = Brush.linearGradient(
    colors = listOf(BrandGold, BrandCopperSoft, BrandCopper)
)

fun profileThemeGradient(themeKey: String): Brush {
    return when (themeKey) {
        "MIDNIGHT" -> Brush.linearGradient(listOf(Color(0xFF161522), Color(0xFF2A2642), Color(0xFF47375F)))
        "ROSE" -> Brush.linearGradient(listOf(Color(0xFF38121B), Color(0xFF8C2D42), BrandCopperSoft))
        "EMERALD" -> Brush.linearGradient(listOf(Color(0xFF0A241C), Color(0xFF115E48), Color(0xFF2EA87E)))
        "GOLD" -> Brush.linearGradient(listOf(Color(0xFF2E1A0B), Color(0xFF8F491D), BrandGold))
        else -> Brush.linearGradient(listOf(Color(0xFF1C1714), Color(0xFF4A2A1C), Color(0xFF8F4A2A)))
    }
}

fun parseHexColor(hex: String, fallback: Color = BrandCopper): Color {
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
