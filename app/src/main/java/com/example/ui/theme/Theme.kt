package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 4 selectable editorial app themes persisted in DataStore and included in `.fgbackup` snapshots.
 */
enum class ThemeMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean,
    val previewCanvas: Color,
    val previewSurface: Color,
    val previewPrimaryAccent: Color,
    val previewSecondaryAccent: Color
) {
    EDITORIAL_WHITE(
        id = "EDITORIAL_WHITE",
        displayName = "Crystal Prism",
        subtitle = "Light crystal glass with rainbow prism edges",
        isDark = false,
        previewCanvas = CrystalCanvas,
        previewSurface = Color(0xFFFFFFFF),
        previewPrimaryAccent = PrismCyan,
        previewSecondaryAccent = PrismRose
    ),
    OBSIDIAN_BLACK(
        id = "OBSIDIAN_BLACK",
        displayName = "Dark Liquid Glass",
        subtitle = "Pure black glass with subtle ice blue & silver",
        isDark = true,
        previewCanvas = ObsidianCanvas,
        previewSurface = ObsidianSurfaceVariant,
        previewPrimaryAccent = LiquidIceBlue,
        previewSecondaryAccent = LiquidSilver
    ),
    MIDNIGHT_ROYAL_INDIGO(
        id = "MIDNIGHT_ROYAL_INDIGO",
        displayName = "Midnight Indigo",
        subtitle = "Royal indigo with electric violet & cyan",
        isDark = true,
        previewCanvas = IndigoCanvas,
        previewSurface = IndigoSurface,
        previewPrimaryAccent = ElectricViolet,
        previewSecondaryAccent = NeonCyan
    ),
    EMERALD_CORAL_AURORA(
        id = "EMERALD_CORAL_AURORA",
        displayName = "Emerald Aurora",
        subtitle = "Deep teal-slate with emerald & warm coral",
        isDark = true,
        previewCanvas = AuroraCanvas,
        previewSurface = AuroraSurface,
        previewPrimaryAccent = EditorialEmerald,
        previewSecondaryAccent = AuroraCoral
    );

    companion object {
        fun fromId(raw: String?): ThemeMode {
            if (raw.isNullOrBlank()) return OBSIDIAN_BLACK
            return entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
                ?: OBSIDIAN_BLACK
        }
    }
}

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.OBSIDIAN_BLACK }

private val EditorialWhiteColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = EditorialEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = BrandViolet,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = LightHairline
)

private val ObsidianBlackColorScheme = darkColorScheme(
    primary = LiquidIceBlue,
    onPrimary = Color(0xFF05080D),
    primaryContainer = Color(0xFF15202B),
    onPrimaryContainer = LiquidIceBlue,
    secondary = LiquidSilver,
    onSecondary = LiquidBlackBg,
    secondaryContainer = LiquidBlackElevated,
    onSecondaryContainer = LiquidTextPrimary,
    tertiary = BrandCopper,
    onTertiary = Color(0xFF140705),
    background = ObsidianCanvas,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianMuted,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = ObsidianBorder,
    outlineVariant = LiquidGlassSeparator
)

private val MidnightRoyalIndigoColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2E1E5C),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = NeonCyan,
    onSecondary = Color(0xFF05222B),
    secondaryContainer = Color(0xFF103144),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = BrandStarGold,
    onTertiary = Color(0xFF211604),
    background = IndigoCanvas,
    onBackground = IndigoOnSurface,
    surface = IndigoSurface,
    onSurface = IndigoOnSurface,
    surfaceVariant = IndigoSurfaceVariant,
    onSurfaceVariant = IndigoMuted,
    surfaceContainerHigh = IndigoSurfaceHigh,
    outline = IndigoBorder,
    outlineVariant = IndigoBorder
)

private val EmeraldCoralAuroraColorScheme = darkColorScheme(
    primary = EditorialEmerald,
    onPrimary = Color(0xFF032117),
    primaryContainer = Color(0xFF0D3D31),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = AuroraCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF452213),
    onSecondaryContainer = Color(0xFFFFEDD5),
    tertiary = AuroraAmber,
    onTertiary = Color(0xFF261603),
    background = AuroraCanvas,
    onBackground = AuroraOnSurface,
    surface = AuroraSurface,
    onSurface = AuroraOnSurface,
    surfaceVariant = AuroraSurfaceVariant,
    onSurfaceVariant = AuroraMuted,
    surfaceContainerHigh = AuroraSurfaceHigh,
    outline = AuroraBorder,
    outlineVariant = AuroraBorder
)

fun colorSchemeForThemeMode(mode: ThemeMode): ColorScheme = when (mode) {
    ThemeMode.EDITORIAL_WHITE -> EditorialWhiteColorScheme
    ThemeMode.OBSIDIAN_BLACK -> ObsidianBlackColorScheme
    ThemeMode.MIDNIGHT_ROYAL_INDIGO -> MidnightRoyalIndigoColorScheme
    ThemeMode.EMERALD_CORAL_AURORA -> EmeraldCoralAuroraColorScheme
}

val FameShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FameGramTheme(
    themeMode: ThemeMode = ThemeMode.OBSIDIAN_BLACK,
    content: @Composable () -> Unit
) {
    val targetScheme = colorSchemeForThemeMode(themeMode)
    val motionRuntime = com.example.ui.motion.LocalMotionRuntime.current
    val transitionMs = if (motionRuntime.isReducedMotion) 1 else 260
    val animSpec = androidx.compose.animation.core.tween<Color>(durationMillis = transitionMs)

    val animBg = androidx.compose.animation.animateColorAsState(targetScheme.background, animSpec, label = "theme_bg").value
    val animSurface = androidx.compose.animation.animateColorAsState(targetScheme.surface, animSpec, label = "theme_surface").value
    val animSurfaceVariant = androidx.compose.animation.animateColorAsState(targetScheme.surfaceVariant, animSpec, label = "theme_surface_var").value
    val animOnSurface = androidx.compose.animation.animateColorAsState(targetScheme.onSurface, animSpec, label = "theme_on_surface").value
    val animOnBg = androidx.compose.animation.animateColorAsState(targetScheme.onBackground, animSpec, label = "theme_on_bg").value
    val animPrimary = androidx.compose.animation.animateColorAsState(targetScheme.primary, animSpec, label = "theme_primary").value

    val animatedScheme = targetScheme.copy(
        primary = animPrimary,
        background = animBg,
        onBackground = animOnBg,
        surface = animSurface,
        onSurface = animOnSurface,
        surfaceVariant = animSurfaceVariant
    )

    CompositionLocalProvider(
        LocalThemeMode provides themeMode,
        androidx.compose.material3.LocalContentColor provides animatedScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = Typography,
            shapes = FameShapes,
            content = content
        )
    }
}

/**
 * Backward-compatible overload for previews/tests passing boolean `darkTheme`.
 */
@Composable
fun FameGramTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    FameGramTheme(
        themeMode = if (darkTheme) ThemeMode.OBSIDIAN_BLACK else ThemeMode.EDITORIAL_WHITE,
        content = content
    )
}

/**
 * Modern 2x2 studio theme showcase with live mini UI previews usable in Onboarding & Settings.
 */
@Composable
fun ThemeModeSelectorGrid(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = ThemeMode.entries.chunked(2)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val borderColor = if (isSelected) {
                        mode.previewPrimaryAccent
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    }
                    val cardSurface = if (isSelected) {
                        mode.previewPrimaryAccent.copy(alpha = 0.10f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                    val previewTextColor = if (mode.isDark) Color(0xFFE5E7EB) else Color(0xFF1E293B)

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardSurface,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("theme_option_${mode.id.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Sleek mini app-interface preview frame
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(mode.previewCanvas)
                                    .border(
                                        1.dp,
                                        if (mode.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(9.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Mini top bar + mode pill
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(mode.previewPrimaryAccent)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 36.dp, height = 6.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(previewTextColor.copy(alpha = 0.72f))
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(mode.previewPrimaryAccent.copy(alpha = 0.2f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (mode.isDark) "DARK" else "LIGHT",
                                                color = mode.previewPrimaryAccent,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp
                                            )
                                        }
                                    }

                                    // Mini surface card inside theme preview
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(mode.previewSurface)
                                            .padding(horizontal = 7.dp, vertical = 6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.align(Alignment.CenterStart),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(mode.previewSecondaryAccent.copy(alpha = 0.85f))
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 46.dp, height = 5.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(previewTextColor.copy(alpha = 0.65f))
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 28.dp, height = 4.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(previewTextColor.copy(alpha = 0.28f))
                                                )
                                            }
                                        }
                                    }

                                    // Mini bottom accent pill bar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 38.dp, height = 10.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(mode.previewPrimaryAccent)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(mode.previewPrimaryAccent)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(mode.previewSecondaryAccent)
                                            )
                                        }
                                    }
                                }

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(mode.previewCanvas)
                                            .padding(2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected theme",
                                            tint = mode.previewPrimaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
