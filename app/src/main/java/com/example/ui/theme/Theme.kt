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

@Immutable
data class CockpitExtras(
    val voidBg: Color,
    val cardStroke: Color,
    val cardStrokeBright: Color,
    val amberSignal: Color,
    val brakeRed: Color,
    val emeraldReady: Color,
    val cyanGlow: Color,
)

private val DarkExtras = CockpitExtras(
    voidBg = ObsidianVoid,
    cardStroke = CockpitStroke,
    cardStrokeBright = CockpitStrokeBright,
    amberSignal = SignalAmberBright,
    brakeRed = BrakeCrimsonBright,
    emeraldReady = DriveEmerald,
    cyanGlow = ElectricCyanGlow,
)

private val LightExtras = CockpitExtras(
    voidBg = DayVoid,
    cardStroke = DayStroke,
    cardStrokeBright = DayMuted,
    amberSignal = SignalAmber,
    brakeRed = BrakeCrimson,
    emeraldReady = DriveEmerald,
    cyanGlow = DayCyan,
)

val LocalCockpitExtras = staticCompositionLocalOf { DarkExtras }

private val DriveDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = ElectricCyanGlow,
    secondary = DriveEmerald,
    onSecondary = ObsidianVoid,
    secondaryContainer = DriveEmeraldDim,
    onSecondaryContainer = IceWhite,
    tertiary = SignalAmber,
    onTertiary = ObsidianVoid,
    error = BrakeCrimson,
    onError = IceWhite,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = CockpitBase,
    onSurface = IceWhite,
    surfaceVariant = CockpitSurface,
    onSurfaceVariant = SlateText,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = CockpitBase,
    surfaceContainer = CockpitSurface,
    surfaceContainerHigh = CockpitElevated,
    surfaceContainerHighest = CockpitStroke,
    outline = CockpitStroke,
    outlineVariant = CockpitStrokeBright,
)

private val DriveLightScheme = lightColorScheme(
    primary = DayCyan,
    onPrimary = DaySurface,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF15803D),
    onSecondary = DaySurface,
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = SignalAmber,
    onTertiary = DaySurface,
    error = BrakeCrimson,
    onError = DaySurface,
    background = DayVoid,
    onBackground = DayInk,
    surface = DayBase,
    onSurface = DayInk,
    surfaceVariant = DayElevated,
    onSurfaceVariant = DayMuted,
    surfaceContainerLowest = DaySurface,
    surfaceContainerLow = DayBase,
    surfaceContainer = DaySurface,
    surfaceContainerHigh = DayElevated,
    surfaceContainerHighest = DayStroke,
    outline = DayStroke,
    outlineVariant = DayMuted,
)

private val DriveShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DriveOSTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scheme = if (darkTheme) DriveDarkScheme else DriveLightScheme
    val extras = if (darkTheme) DarkExtras else LightExtras

    CompositionLocalProvider(LocalCockpitExtras provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = DriveOSTypography,
            shapes = DriveShapes,
            content = content,
        )
    }
}
