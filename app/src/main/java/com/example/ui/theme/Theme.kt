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
    primary = BrandCopper,
    onPrimary = Color(0xFFFFFBF7),
    primaryContainer = Color(0xFF422214),
    onPrimaryContainer = Color(0xFFFFDFC9),
    secondary = BrandAmber,
    onSecondary = Color(0xFF211509),
    secondaryContainer = Color(0xFF3A2817),
    onSecondaryContainer = Color(0xFFFFE4C4),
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
    outlineVariant = Color(0xFF242128)
)

private val FameLightColorScheme = lightColorScheme(
    primary = BrandCopperDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5D4),
    onPrimaryContainer = Color(0xFF401908),
    secondary = Color(0xFFB9772B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFECD6),
    onSecondaryContainer = Color(0xFF382005),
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
    outlineVariant = Color(0xFFEAE1D7)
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
