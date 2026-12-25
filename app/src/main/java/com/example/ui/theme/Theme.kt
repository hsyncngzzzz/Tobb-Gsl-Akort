package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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

@Immutable
data class TunerPalette(
    val inTune: Color,
    val inTuneContainer: Color,
    val slightDrift: Color,
    val outOfTune: Color,
    val outOfTuneContainer: Color,
    val hairline: Color,
    val meterTrack: Color,
    val meterMajorTick: Color,
    val meterMinorTick: Color,
    val accentGlow: Color,
    val mutedText: Color,
)

private val LightTunerPalette = TunerPalette(
    inTune = MintInTuneLight,
    inTuneContainer = MintInTuneBgLight,
    slightDrift = PeachDriftLight,
    outOfTune = DustyRoseLight,
    outOfTuneContainer = DustyRoseBgLight,
    hairline = PastelOutlineSoft,
    meterTrack = PastelSurfaceHighest,
    meterMajorTick = SoftInk.copy(alpha = 0.55f),
    meterMinorTick = TaupeMuted.copy(alpha = 0.5f),
    accentGlow = SagePrimary,
    mutedText = TaupeMuted,
)

private val DarkTunerPalette = TunerPalette(
    inTune = MintInTuneDark,
    inTuneContainer = MintInTuneBgDark,
    slightDrift = PeachDriftDark,
    outOfTune = DustyRoseDark,
    outOfTuneContainer = DustyRoseBgDark,
    hairline = DuskOutlineSoft,
    meterTrack = DuskSurfaceHighest,
    meterMajorTick = SoftCreamText.copy(alpha = 0.65f),
    meterMinorTick = MistMuted.copy(alpha = 0.55f),
    accentGlow = SageMist,
    mutedText = MistMuted,
)

val LocalTunerPalette = staticCompositionLocalOf { LightTunerPalette }

private val LightColorScheme = lightColorScheme(
    primary = SagePrimary,
    onPrimary = Color.White,
    primaryContainer = SageContainer,
    onPrimaryContainer = SageOnContainer,
    secondary = BlushSecondary,
    onSecondary = Color.White,
    secondaryContainer = BlushContainer,
    onSecondaryContainer = SoftInk,
    tertiary = MintInTuneLight,
    onTertiary = Color.White,
    background = PastelBg,
    onBackground = SoftInk,
    surface = PastelSurface,
    onSurface = SoftInk,
    surfaceVariant = PastelSurfaceHigh,
    onSurfaceVariant = PebbleText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCF9F5),
    surfaceContainer = PastelSurfaceHigh,
    surfaceContainerHigh = PastelSurfaceHighest,
    surfaceContainerHighest = Color(0xFFE3DBD0),
    outline = PastelOutline,
    outlineVariant = PastelOutlineSoft,
    error = DustyRoseLight,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = SageMist,
    onPrimary = Color(0xFF1A2A23),
    primaryContainer = SageMistContainer,
    onPrimaryContainer = SageMistOnContainer,
    secondary = BlushMist,
    onSecondary = Color(0xFF281F1E),
    secondaryContainer = BlushMistContainer,
    onSecondaryContainer = SoftCreamText,
    tertiary = MintInTuneDark,
    onTertiary = Color(0xFF13261E),
    background = DuskBg,
    onBackground = SoftCreamText,
    surface = DuskSurface,
    onSurface = SoftCreamText,
    surfaceVariant = DuskSurfaceHigh,
    onSurfaceVariant = MistText,
    surfaceContainerLowest = Color(0xFF17191B),
    surfaceContainerLow = DuskSurface,
    surfaceContainer = DuskSurfaceHigh,
    surfaceContainerHigh = DuskSurfaceHighest,
    surfaceContainerHighest = Color(0xFF42474C),
    outline = DuskOutline,
    outlineVariant = DuskOutlineSoft,
    error = DustyRoseDark,
    onError = Color(0xFF2B1819),
)

val LuthierShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

enum class ThemeMode { DARK, LIGHT, SYSTEM }

@Composable
fun LuthierAkortTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val tunerPalette = if (isDark) DarkTunerPalette else LightTunerPalette

    CompositionLocalProvider(LocalTunerPalette provides tunerPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LuthierTypography,
            shapes = LuthierShapes,
            content = content,
        )
    }
}

object LuthierTheme {
    val palette: TunerPalette
        @Composable get() = LocalTunerPalette.current
}
