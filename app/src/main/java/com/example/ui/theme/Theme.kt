package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DhoniColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = GoldInk,
    primaryContainer = GoldDeep,
    onPrimaryContainer = WarmCreamText,
    secondary = EmeraldFeltBright,
    onSecondary = WarmCreamText,
    secondaryContainer = FrameElevated,
    onSecondaryContainer = WarmCreamText,
    tertiary = MoneyGainGreen,
    onTertiary = WarmCreamText,
    background = FrameDark,
    onBackground = WarmCreamText,
    surface = FrameSurface,
    onSurface = WarmCreamText,
    surfaceVariant = FrameElevated,
    onSurfaceVariant = MutedSlate,
    outline = FrameBorder,
    error = MoneyLossRed,
    onError = WarmCreamText,
    errorContainer = MoneyLossBg,
    onErrorContainer = MoneyLossRed
)

private val DhoniShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DhoniTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DhoniColorScheme,
        typography = Typography,
        shapes = DhoniShapes,
        content = content
    )
}
