package com.foliomind.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Material 3 light colour scheme derived from the Premium Minimal palette (docs 26 §2).
 * Radius: cards 16-20dp, controls 12-14dp, chips fully rounded.
 */
private val FolioLightScheme = lightColorScheme(
    primary = FolioColors.Primary,
    onPrimary = FolioColors.Surface,
    secondary = FolioColors.Secondary,
    onSecondary = FolioColors.Surface,
    tertiary = FolioColors.SoftAccent,
    background = FolioColors.Background,
    onBackground = FolioColors.TextPrimary,
    surface = FolioColors.Surface,
    onSurface = FolioColors.TextPrimary,
    onSurfaceVariant = FolioColors.TextSecondary,
    outline = FolioColors.Border,
    error = FolioColors.Error,
    onError = FolioColors.Surface
)

/** Dark theme (docs 26 §9: light first, dark after contrast validation). */
private val FolioDarkScheme = darkColorScheme(
    primary = Color(0xFF9C8DFF),
    onPrimary = Color(0xFF191A2E),
    secondary = FolioColors.Secondary,
    onSecondary = Color(0xFF191A2E),
    tertiary = Color(0xFF3A3560),
    background = Color(0xFF0F1020),
    onBackground = Color(0xFFECECF5),
    surface = Color(0xFF17182B),
    onSurface = Color(0xFFECECF5),
    onSurfaceVariant = Color(0xFFA0A1B4),
    outline = Color(0xFF2A2B3D),
    error = Color(0xFFE2727E),
    onError = Color(0xFF1B0E10)
)

private val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),      // controls
    medium = RoundedCornerShape(16.dp),     // cards
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// Typography: Inter on desktop, Roboto fallback on Android (docs 26 §2).
private val FolioTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, letterSpacing = 0.1.sp)
)

@Composable
fun FolioTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) FolioDarkScheme else FolioLightScheme,
        shapes = FolioShapes,
        typography = FolioTypography,
        content = content
    )
}
