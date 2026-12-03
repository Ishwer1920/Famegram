package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// FameGram v5.3.0 Visual Identity — Anchored to the New Aperture-Starburst Logo (EVOKIN STUDIOS)
val BrandApertureMagenta = Color(0xFFDF2B8F)
val BrandSunsetCoral = Color(0xFFFF5C67)
val BrandTangerine = Color(0xFFFF9560)
val BrandStarGold = Color(0xFFF8CF58)
val BrandObsidianInk = Color(0xFF12111D)

// Harmonized signature brand tokens (calibrated to the new FameGram logo gradient)
val BrandCopper = Color(0xFFFF6E5E)       // Vibrant coral-tangerine primary accent
val BrandCopperDark = Color(0xFFD93B6B)   // Deep sunset magenta-rose
val BrandCopperSoft = Color(0xFFFF9560)   // Warm tangerine highlight
val BrandCopperGlow = Color(0xFFFFC178)   // Luminous solar peach glow
val BrandTerracotta = Color(0xFFE94B76)   // Vivid rose-coral accent

// Preserved semantic brand tokens harmonized to the Midnight Obsidian & Sunset Aperture palette
val BrandCoral = Color(0xFFFF5C67)
val BrandLiveRed = Color(0xFFFF3355)
val BrandMagenta = Color(0xFFDF2B8F)
val BrandViolet = Color(0xFF9E7BFF)
val BrandRoyalPurple = Color(0xFF6B4CE6)
val BrandAmber = Color(0xFFF7B955)
val BrandAmberDeep = Color(0xFFFF7A59)
val BrandGold = Color(0xFFF8CF58)
val BrandVerifiedBlue = Color(0xFF38BDF8)
val BrandEmerald = Color(0xFF22C55E)
val BrandCoinGold = Color(0xFFF8C146)
val ChatSentCoral = Color(0xFFE63E7A)

// Convenience aliases for upgraded social/wallet/communities screens
val FameAmber = BrandAmber
val FameAmberSoft = BrandCopperSoft
val FameEmerald = BrandEmerald
val FameGold = BrandGold
val FameRose = BrandCoral

// 2026 v6.0 OLED Obsidian, Bento-Grid & Surgical Glassmorphism Tokens
val OledObsidian = Color(0xFF08090E)
val BentoCardSurface = Color(0xFF111420)
val BentoCardPressed = Color(0xFF181C2C)
val ElectricViolet = Color(0xFF7C3AED)
val ElectricVioletGlow = Color(0xFF9333EA)
val NeonCyan = Color(0xFF06B6D4)
val SurgicalGlassBg = Color(0xCC121522)
val SurgicalGlassBorder = Color(0x2EFFFFFF)
val VioletCyanGradient = Brush.linearGradient(
    colors = listOf(ElectricViolet, ElectricVioletGlow, NeonCyan)
)

// Deep Midnight OLED Obsidian Surfaces
val DarkBackground = OledObsidian
val DarkSurface = BentoCardSurface
val DarkSurfaceVariant = BentoCardPressed
val DarkSurfaceHigh = Color(0xFF1F2438)
val DarkOnSurface = Color(0xFFF8F6FC)
val DarkOnSurfaceMuted = Color(0xFFA6A3BD)
val DarkOutline = Color(0xFF2B3048)

// Translucent Surgical Glass Tokens
val GlassPanelDark = SurgicalGlassBg
val GlassPanelElevated = Color(0xDE181C2C)
val GlassBorderDark = SurgicalGlassBorder
val GlassPillDark = SurgicalGlassBg

// Crisp Luminous Editorial Light Palette (Clean White + Soft Sky Slate + Electric Blue)
val ElectricBlue = Color(0xFF1D6FF2)
val SkyBlueSoft = Color(0xFFEFF6FF)
val LightBackground = Color(0xFFF7F9FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEFF4FB)
val LightSurfaceHigh = Color(0xFFE2ECF8)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceMuted = Color(0xFF64748B)
val LightOutline = Color(0xFFD8E2F0)

// Signature FameGram New-Logo Gradient (Magenta -> Coral -> Tangerine -> Star Gold)
val FameLogoGradient = Brush.linearGradient(
    colors = listOf(BrandApertureMagenta, BrandSunsetCoral, BrandTangerine, BrandStarGold)
)

val EvokinStudioGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF1A162D), Color(0xFF36193B), Color(0xFF7D2558), BrandSunsetCoral)
)

val CopperPrimaryGradient = Brush.linearGradient(
    colors = listOf(BrandApertureMagenta, BrandSunsetCoral, BrandTangerine)
)

val StoryRingGradient = Brush.linearGradient(
    colors = listOf(BrandStarGold, BrandTangerine, BrandSunsetCoral, BrandApertureMagenta)
)

// Luminous Cred / Progress Ring gradient matching the new aperture spectrum
val CredRingGradient = Brush.sweepGradient(
    colors = listOf(
        BrandApertureMagenta,
        BrandSunsetCoral,
        BrandTangerine,
        BrandStarGold,
        BrandViolet,
        BrandApertureMagenta
    )
)

val CreateOrbGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF1D6FF2), Color(0xFF0EA5E9), Color(0xFF38BDF8))
)

val PremiumLuxuryGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF1B142C), Color(0xFF6B1E5C), BrandSunsetCoral, BrandStarGold)
)

val PremiumGoldGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFFECAD), BrandStarGold, BrandTangerine)
)

val VerifiedGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF38BDF8), Color(0xFF2563EB))
)

val GoldEmpireGradient = Brush.linearGradient(
    colors = listOf(BrandStarGold, BrandTangerine, BrandSunsetCoral)
)

fun profileThemeGradient(themeKey: String): Brush {
    return when (themeKey) {
        "MIDNIGHT" -> Brush.linearGradient(listOf(Color(0xFF12111D), Color(0xFF261E45), Color(0xFF4F2B6B)))
        "ROSE" -> Brush.linearGradient(listOf(Color(0xFF2B1024), Color(0xFF91205A), BrandSunsetCoral))
        "EMERALD" -> Brush.linearGradient(listOf(Color(0xFF0A241C), Color(0xFF115E48), Color(0xFF2EA87E)))
        "GOLD" -> Brush.linearGradient(listOf(Color(0xFF2B180E), Color(0xFF9A4C22), BrandStarGold))
        else -> Brush.linearGradient(listOf(Color(0xFF1A1228), Color(0xFF6D1F58), BrandSunsetCoral, BrandTangerine))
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
