package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val FameDarkColorScheme = darkColorScheme(
    primary = BrandCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF421226),
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = BrandAmber,
    onSecondary = Color(0xFF1F1406),
    secondaryContainer = Color(0xFF3E260C),
    onSecondaryContainer = Color(0xFFFFE0B8),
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
    outlineVariant = Color(0xFF222232)
)

private val FameLightColorScheme = lightColorScheme(
    primary = BrandMagenta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE4EC),
    onPrimaryContainer = Color(0xFF4B0721),
    secondary = Color(0xFFE06B00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE8D1),
    onSecondaryContainer = Color(0xFF3A1A00),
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
    outlineVariant = Color(0xFFE9E9F2)
)

val FameShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
