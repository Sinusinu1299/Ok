package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

@Immutable
data class StudioPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val deckStroke: Color,
    val safeAccent: Color,
    val safeAccentContainer: Color,
    val spatialAccent: Color,
    val spatialAccentContainer: Color,
    val cautionAccent: Color,
    val cautionContainer: Color,
    val peakAccent: Color,
    val peakContainer: Color,
    val dialTrackInactive: Color,
    val dialCenterCore: Color
)

private val DarkStudioPalette = StudioPalette(
    isDark = true,
    bgTop = Color(0xFF10141B),
    bgBottom = ObsidianBg,
    deckStroke = ObsidianStroke,
    safeAccent = SignalLime,
    safeAccentContainer = SignalLimeDim,
    spatialAccent = ElectricCyan,
    spatialAccentContainer = ElectricCyanDim,
    cautionAccent = CautionAmber,
    cautionContainer = CautionAmberDim,
    peakAccent = PeakCoral,
    peakContainer = PeakCoralDim,
    dialTrackInactive = Color(0xFF222A36),
    dialCenterCore = Color(0xFF141921)
)

private val LightStudioPalette = StudioPalette(
    isDark = false,
    bgTop = Color(0xFFF8FAFC),
    bgBottom = StudioLightBg,
    deckStroke = StudioLightStroke,
    safeAccent = SignalLimeLight,
    safeAccentContainer = SignalLimeLightContainer,
    spatialAccent = ElectricCyanLight,
    spatialAccentContainer = ElectricCyanLightContainer,
    cautionAccent = CautionAmberLight,
    cautionContainer = Color(0xFFFEF3C7),
    peakAccent = PeakCoralLight,
    peakContainer = Color(0xFFFEE2E2),
    dialTrackInactive = Color(0xFFD5DCE6),
    dialCenterCore = Color(0xFFFFFFFF)
)

val LocalStudioPalette = staticCompositionLocalOf { DarkStudioPalette }

private val DarkColorScheme = darkColorScheme(
    primary = SignalLime,
    onPrimary = OnSignalLime,
    primaryContainer = SignalLimeDim,
    onPrimaryContainer = SignalLime,
    secondary = ElectricCyan,
    onSecondary = OnElectricCyan,
    secondaryContainer = ElectricCyanDim,
    onSecondaryContainer = ElectricCyan,
    tertiary = CautionAmber,
    onTertiary = Color(0xFF1F1400),
    background = ObsidianBg,
    onBackground = ObsidianText,
    surface = ObsidianSurface,
    onSurface = ObsidianText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianStroke,
    outlineVariant = Color(0xFF1F2631),
    error = PeakCoral,
    onError = Color.White,
    errorContainer = PeakCoralDim,
    onErrorContainer = PeakCoral
)

private val LightColorScheme = lightColorScheme(
    primary = SignalLimeLight,
    onPrimary = Color.White,
    primaryContainer = SignalLimeLightContainer,
    onPrimaryContainer = Color(0xFF1F3B00),
    secondary = ElectricCyanLight,
    onSecondary = Color.White,
    secondaryContainer = ElectricCyanLightContainer,
    onSecondaryContainer = Color(0xFF003B59),
    tertiary = CautionAmberLight,
    onTertiary = Color.White,
    background = StudioLightBg,
    onBackground = StudioLightText,
    surface = StudioLightSurface,
    onSurface = StudioLightText,
    surfaceVariant = StudioLightSurfaceHigh,
    onSurfaceVariant = StudioLightMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = StudioLightSurface,
    surfaceContainerHigh = StudioLightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFDDE3EC),
    outline = StudioLightStroke,
    outlineVariant = Color(0xFFE5EAF0),
    error = PeakCoralLight,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = PeakCoralLight
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AwaazBoostTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = themeMode == ThemeMode.DARK
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val studioPalette = if (isDark) DarkStudioPalette else LightStudioPalette

    CompositionLocalProvider(LocalStudioPalette provides studioPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object StudioTheme {
    val palette: StudioPalette
        @Composable get() = LocalStudioPalette.current
}
