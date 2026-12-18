package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexDarkColorScheme = darkColorScheme(
    primary = ApexCrimson,
    onPrimary = TextPrimary,
    primaryContainer = ApexCrimsonDark,
    onPrimaryContainer = TextPrimary,
    secondary = NitroCyan,
    onSecondary = CarbonBlack,
    secondaryContainer = NitroCyanDark,
    onSecondaryContainer = NitroCyan,
    tertiary = TrophyGold,
    onTertiary = CarbonBlack,
    tertiaryContainer = TrophyGoldDark,
    onTertiaryContainer = TrophyGold,
    background = CarbonBlack,
    onBackground = TextPrimary,
    surface = PitSurface,
    onSurface = TextPrimary,
    surfaceVariant = PitSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = PitSurfaceElevated,
    surfaceContainerHighest = PitSurfaceBright,
    outline = OutlineSubtle,
    error = HazardRose,
    onError = CarbonBlack,
)

val ApexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ApexRushTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ApexDarkColorScheme,
        typography = ApexTypography,
        shapes = ApexShapes,
        content = content,
    )
}
