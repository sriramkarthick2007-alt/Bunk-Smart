package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AccentTheme(
    val label: String,
    val lightPrimary: Color,
    val lightPrimaryContainer: Color,
    val onLightPrimaryContainer: Color,
    val lightSecondary: Color,
    val darkPrimary: Color,
    val darkPrimaryContainer: Color,
    val onDarkPrimaryContainer: Color,
    val darkSecondary: Color,
) {
    EMERALD(
        label = "Emerald Green",
        lightPrimary = Color(0xFF059669),
        lightPrimaryContainer = Color(0xFFD1FAE5),
        onLightPrimaryContainer = Color(0xFF065F46),
        lightSecondary = Color(0xFF0D9488),
        darkPrimary = Color(0xFF34D399),
        darkPrimaryContainer = Color(0xFF065F46),
        onDarkPrimaryContainer = Color(0xFFD1FAE5),
        darkSecondary = Color(0xFF2DD4BF),
    ),
    ELECTRIC_BLUE(
        label = "Electric Blue",
        lightPrimary = Color(0xFF2563EB),
        lightPrimaryContainer = Color(0xFFDBEAFE),
        onLightPrimaryContainer = Color(0xFF1E3A8A),
        lightSecondary = Color(0xFF0284C7),
        darkPrimary = Color(0xFF60A5FA),
        darkPrimaryContainer = Color(0xFF1E3A8A),
        onDarkPrimaryContainer = Color(0xFFDBEAFE),
        darkSecondary = Color(0xFF38BDF8),
    ),
    PURPLE(
        label = "Purple",
        lightPrimary = Color(0xFF7C3AED),
        lightPrimaryContainer = Color(0xFFEDE9FE),
        onLightPrimaryContainer = Color(0xFF4C1D95),
        lightSecondary = Color(0xFF9333EA),
        darkPrimary = Color(0xFFA78BFA),
        darkPrimaryContainer = Color(0xFF4C1D95),
        onDarkPrimaryContainer = Color(0xFFEDE9FE),
        darkSecondary = Color(0xFFC084FC),
    ),
    SUNSET_ORANGE(
        label = "Sunset Orange",
        lightPrimary = Color(0xFFEA580C),
        lightPrimaryContainer = Color(0xFFFFEDD5),
        onLightPrimaryContainer = Color(0xFF9A3412),
        lightSecondary = Color(0xFFD97706),
        darkPrimary = Color(0xFFFB923C),
        darkPrimaryContainer = Color(0xFF9A3412),
        onDarkPrimaryContainer = Color(0xFFFFEDD5),
        darkSecondary = Color(0xFFFBBF24),
    );

    companion object {
        fun fromStored(value: String?): AccentTheme =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ELECTRIC_BLUE
    }
}

// Primary Brand Accents (Academic Cobalt / Electric Indigo)
val CobaltLight = Color(0xFF2563EB)
val CobaltLightContainer = Color(0xFFDBEAFE)
val OnCobaltLightContainer = Color(0xFF1E3A8A)

val CobaltDark = Color(0xFF60A5FA)
val CobaltDarkContainer = Color(0xFF1E3A8A)
val OnCobaltDarkContainer = Color(0xFFDBEAFE)

// Surfaces & Neutrals
val LightBackground = Color(0xFFF6F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEF2F8)
val LightOutline = Color(0xFFE2E8F0)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

val DarkBackground = Color(0xFF090E1A)
val DarkSurface = Color(0xFF111827)
val DarkSurfaceVariant = Color(0xFF1E293B)
val DarkOutline = Color(0xFF283548)
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFF94A3B8)

// Semantic Status Palette
@Immutable
data class BunkSemanticColors(
    val safe: Color,
    val safeContainer: Color,
    val onSafeContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val onCriticalContainer: Color,
    val neutralBadge: Color,
    val neutralBadgeContainer: Color,
    val cardBorder: Color,
    val ringTrack: Color,
)

val LightBunkColors = BunkSemanticColors(
    safe = Color(0xFF059669),
    safeContainer = Color(0xFFD1FAE5),
    onSafeContainer = Color(0xFF065F46),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF92400E),
    critical = Color(0xFFDC2626),
    criticalContainer = Color(0xFFFEE2E2),
    onCriticalContainer = Color(0xFF991B1B),
    neutralBadge = Color(0xFF64748B),
    neutralBadgeContainer = Color(0xFFF1F5F9),
    cardBorder = LightOutline,
    ringTrack = Color(0xFFE2E8F0),
)

val DarkBunkColors = BunkSemanticColors(
    safe = Color(0xFF34D399),
    safeContainer = Color(0xFF064E3B),
    onSafeContainer = Color(0xFFA7F3D0),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF78350F),
    onWarningContainer = Color(0xFFFDE68A),
    critical = Color(0xFFF87171),
    criticalContainer = Color(0xFF7F1D1D),
    onCriticalContainer = Color(0xFFFECACA),
    neutralBadge = Color(0xFF94A3B8),
    neutralBadgeContainer = Color(0xFF1E293B),
    cardBorder = DarkOutline,
    ringTrack = Color(0xFF1E293B),
)

val LocalBunkColors = staticCompositionLocalOf { LightBunkColors }
