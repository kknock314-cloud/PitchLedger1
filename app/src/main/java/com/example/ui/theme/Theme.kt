package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorBorderSubtle = androidx.compose.ui.graphics.Color(0xFF1E2B38)

private val PitchLedgerDarkColorScheme = darkColorScheme(
    primary = TurfEmerald,
    onPrimary = OnEmerald,
    primaryContainer = TurfEmeraldContainer,
    onPrimaryContainer = TurfEmeraldOnContainer,
    secondary = FloodlightAmber,
    onSecondary = OnAmber,
    secondaryContainer = FloodlightAmberContainer,
    onSecondaryContainer = FloodlightAmberOnContainer,
    tertiary = SkyInfo,
    onTertiary = StadiumObsidian,
    tertiaryContainer = SkyInfoContainer,
    onTertiaryContainer = SkyInfoOnContainer,
    error = LiveCrimson,
    onError = InkPrimary,
    errorContainer = LiveCrimsonContainer,
    onErrorContainer = LiveCrimsonOnContainer,
    background = StadiumObsidian,
    onBackground = InkPrimary,
    surface = StadiumSurface,
    onSurface = InkPrimary,
    surfaceVariant = StadiumCard,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = StadiumObsidian,
    surfaceContainerLow = StadiumSurface,
    surfaceContainer = StadiumCard,
    surfaceContainerHigh = StadiumCardElevated,
    surfaceContainerHighest = StadiumBorder,
    outline = StadiumBorder,
    outlineVariant = ColorBorderSubtle
)

val PitchLedgerShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PitchLedgerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PitchLedgerDarkColorScheme,
        typography = Typography,
        shapes = PitchLedgerShapes,
        content = content
    )
}
