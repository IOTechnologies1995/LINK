package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

@Immutable
data class LinkColorTokens(
    val accent: Color,
    val onAccent: Color,
    val accentBright: Color,
    val accentContainer: Color,
    val accentBorderGlow: Color,
    val accentGlowSoft: Color,
    val backgroundTopTint: Color,
    val overlayCenterTint: Color,
)

fun buildLinkColorTokens(accentArgb: Long): LinkColorTokens {
    val accent = Color(accentArgb)
    val onAccent = if (accent.luminance() > 0.34f) VoidBlack else PureWhite
    val accentBright = lerp(accent, PureWhite, 0.35f)
    val accentContainer = lerp(Color(0xFF070C12), accent, 0.22f)
    val accentBorderGlow = accent.copy(alpha = 0.56f)
    val accentGlowSoft = accent.copy(alpha = 0.22f)
    val backgroundTopTint = lerp(VoidBlack, accent, 0.08f)
    val overlayCenterTint = lerp(VoidBlack, accent, 0.16f)

    return LinkColorTokens(
        accent = accent,
        onAccent = onAccent,
        accentBright = accentBright,
        accentContainer = accentContainer,
        accentBorderGlow = accentBorderGlow,
        accentGlowSoft = accentGlowSoft,
        backgroundTopTint = backgroundTopTint,
        overlayCenterTint = overlayCenterTint,
    )
}

val LocalLinkColors = staticCompositionLocalOf {
    buildLinkColorTokens(0xFF00F0FFL)
}

private object ColorTokens {
    val HighestSurface = Color(0xFF1E2B3B)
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
    accentArgb: Long = 0xFF00F0FFL,
    content: @Composable () -> Unit,
) {
    val palette = remember(accentArgb) { buildLinkColorTokens(accentArgb) }
    val colorScheme = remember(palette) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.accentBright,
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
    }

    CompositionLocalProvider(LocalLinkColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LinkTypography,
            shapes = LinkShapes,
            content = content,
        )
    }
}
