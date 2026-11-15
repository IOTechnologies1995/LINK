package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LinkDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidBlack,
    primaryContainer = DeepCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = SilverGrey,
    onSecondary = VoidBlack,
    secondaryContainer = ElevatedCarbon,
    onSecondaryContainer = PureWhite,
    tertiary = SignalEmerald,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = PureWhite,
    surface = ObsidianSurface,
    onSurface = PureWhite,
    surfaceVariant = CarbonPanel,
    onSurfaceVariant = SilverGrey,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = CarbonPanel,
    surfaceContainerHigh = ElevatedCarbon,
    surfaceContainerHighest = ColorTokens.HighestSurface,
    outline = GraphiteBorder,
    outlineVariant = SubtleGridLine,
    error = CrimsonAlert,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert,
)

private object ColorTokens {
    val HighestSurface = androidx.compose.ui.graphics.Color(0xFF1E2B3B)
}

private val LinkShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LinkTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LinkDarkColorScheme,
        typography = LinkTypography,
        shapes = LinkShapes,
        content = content,
    )
}
