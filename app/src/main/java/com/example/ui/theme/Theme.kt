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
        displayName = "Editorial White",
        subtitle = "Clean paper-white, slate ink & emerald",
        isDark = false,
        previewCanvas = LightBackground,
        previewSurface = LightSurface,
        previewPrimaryAccent = EditorialEmerald,
        previewSecondaryAccent = ElectricBlue
    ),
    OBSIDIAN_BLACK(
        id = "OBSIDIAN_BLACK",
        displayName = "Obsidian Black",
        subtitle = "True OLED black with crisp white & cyan",
        isDark = true,
        previewCanvas = ObsidianCanvas,
        previewSurface = ObsidianSurface,
        previewPrimaryAccent = NeonCyan,
        previewSecondaryAccent = ObsidianOnSurface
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
            if (raw.isNullOrBlank()) return EDITORIAL_WHITE
            return entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
                ?: EDITORIAL_WHITE
        }
    }
}

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.EDITORIAL_WHITE }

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
    primary = NeonCyan,
    onPrimary = Color(0xFF041318),
    primaryContainer = Color(0xFF102A33),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = ObsidianOnSurface,
    onSecondary = Color(0xFF050609),
    secondaryContainer = Color(0xFF1D2230),
    onSecondaryContainer = Color(0xFFF8FAFC),
    tertiary = BrandSunsetCoral,
    onTertiary = Color.White,
    background = ObsidianCanvas,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianMuted,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder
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
    themeMode: ThemeMode = ThemeMode.EDITORIAL_WHITE,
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

    CompositionLocalProvider(LocalThemeMode provides themeMode) {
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
 * Clean 2x2 editorial theme selector usable in both Settings and Onboarding for instant switching.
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val borderColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("theme_option_${mode.id.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Mini live palette swatch bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(mode.previewCanvas)
                                    .border(1.dp, Color.Gray.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                                    .padding(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.align(Alignment.CenterStart),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(mode.previewSurface)
                                            .border(1.dp, Color.Gray.copy(alpha = 0.3f), CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(mode.previewPrimaryAccent)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(mode.previewSecondaryAccent)
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected theme",
                                        tint = mode.previewPrimaryAccent,
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .size(18.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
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
