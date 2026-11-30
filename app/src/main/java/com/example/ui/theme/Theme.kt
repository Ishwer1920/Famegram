package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FameDarkColorScheme = darkColorScheme(
    primary = BrandSunsetCoral,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3E1930),
    onPrimaryContainer = Color(0xFFFFD8E4),
    secondary = BrandStarGold,
    onSecondary = Color(0xFF211604),
    secondaryContainer = Color(0xFF362714),
    onSecondaryContainer = Color(0xFFFFEAB8),
    tertiary = BrandViolet,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = Color(0xFF252338)
)

private val FameLightColorScheme = lightColorScheme(
    primary = BrandApertureMagenta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9EC),
    onPrimaryContainer = Color(0xFF3E0023),
    secondary = Color(0xFFD66A2B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE8D6),
    onSecondaryContainer = Color(0xFF381A05),
    tertiary = BrandRoyalPurple,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = Color(0xFFE7E0F0)
)

val FameShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FameGramTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FameDarkColorScheme else FameLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FameShapes,
        content = content
    )
}
