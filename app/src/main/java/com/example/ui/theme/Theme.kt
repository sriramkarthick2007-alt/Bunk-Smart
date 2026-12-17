package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun buildDarkColorScheme(accent: AccentTheme): ColorScheme = darkColorScheme(
    primary = accent.darkPrimary,
    onPrimary = Color(0xFF090E1A),
    primaryContainer = accent.darkPrimaryContainer,
    onPrimaryContainer = accent.onDarkPrimaryContainer,
    secondary = accent.darkSecondary,
    onSecondary = Color(0xFF090E1A),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = accent.onDarkPrimaryContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

private fun buildLightColorScheme(accent: AccentTheme): ColorScheme = lightColorScheme(
    primary = accent.lightPrimary,
    onPrimary = Color.White,
    primaryContainer = accent.lightPrimaryContainer,
    onPrimaryContainer = accent.onLightPrimaryContainer,
    secondary = accent.lightSecondary,
    onSecondary = Color.White,
    secondaryContainer = accent.lightPrimaryContainer,
    onSecondaryContainer = accent.onLightPrimaryContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
)

private val BunkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BunkSmartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentTheme: AccentTheme = AccentTheme.ELECTRIC_BLUE,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) buildDarkColorScheme(accentTheme) else buildLightColorScheme(accentTheme)
    val semanticColors = if (darkTheme) DarkBunkColors else LightBunkColors

    CompositionLocalProvider(LocalBunkColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BunkShapes,
            content = content,
        )
    }
}
