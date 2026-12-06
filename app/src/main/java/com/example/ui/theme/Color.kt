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

// 1. Editorial White (Default — FameGram 4.0 Clean Photographic Social Canvas)
val ElectricBlue = Color(0xFF2563EB)
val EditorialEmerald = Color(0xFF10B981)
val SkyBlueSoft = Color(0xFFEFF6FF)
val LightBackground = Color(0xFFF8F9FB)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF1F3F7)
val LightSurfaceHigh = Color(0xFFE5E8F0)
val LightOnSurface = Color(0xFF151515)
val LightOnSurfaceMuted = Color(0xFF777777)
val LightOutline = Color(0xFFD5D8E0)
val LightHairline = Color(0xFFE9E9ED)

// FameGram 4.0 Signature Accents (Editorial Coral + Champagne Gold for rare milestones)
val FameCoralLight = Color(0xFFFF5733)
val FameCoralDark = Color(0xFFFF7052)
val ChampagneGold = Color(0xFFF5D08A)
val DarkCinematicCanvas = Color(0xFF101114)
val DarkCinematicSurface = Color(0xFF1B1C20)
val DarkCinematicDivider = Color(0xFF2A2B31)

// 2. Obsidian Black (Cinematic Dark)
val ObsidianCanvas = Color(0xFF050609)
val ObsidianSurface = Color(0xFF11131A)
val ObsidianSurfaceVariant = Color(0xFF171A24)
val ObsidianSurfaceHigh = Color(0xFF202534)
val ObsidianOnSurface = Color(0xFFF8FAFC)
val ObsidianMuted = Color(0xFF94A3B8)
val ObsidianBorder = Color(0xFF1E2230)

// 3. Midnight Royal Indigo
val IndigoCanvas = Color(0xFF0B1021)
val IndigoSurface = Color(0xFF131B36)
val IndigoSurfaceVariant = Color(0xFF1B264A)
val IndigoSurfaceHigh = Color(0xFF24325E)
val IndigoOnSurface = Color(0xFFF8FAFC)
val IndigoMuted = Color(0xFFA5B4FC)
val IndigoBorder = Color(0xFF27345E)

// 4. Emerald & Coral Aurora
val AuroraCanvas = Color(0xFF0A191E)
val AuroraSurface = Color(0xFF11262D)
val AuroraSurfaceVariant = Color(0xFF17333C)
val AuroraSurfaceHigh = Color(0xFF1F424D)
val AuroraOnSurface = Color(0xFFF0FDF4)
val AuroraMuted = Color(0xFF99C2C9)
val AuroraBorder = Color(0xFF1F434D)
val AuroraCoral = Color(0xFFF97316)
val AuroraAmber = Color(0xFFF59E0B)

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
