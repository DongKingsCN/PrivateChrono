package com.privatechrono.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AppColorScheme = lightColorScheme(
    primary = Plum,
    onPrimary = PureWhite,
    primaryContainer = PlumContainer,
    onPrimaryContainer = PlumDark,
    inversePrimary = ColorTokens.InversePrimary,
    secondary = Rose,
    onSecondary = PureWhite,
    secondaryContainer = RoseContainer,
    onSecondaryContainer = RoseDark,
    tertiary = Amber,
    onTertiary = PureWhite,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberDark,
    background = Cream,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = Blush,
    onSurfaceVariant = MutedInk,
    surfaceTint = Plum,
    inverseSurface = Ink,
    inverseOnSurface = Cream,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorDark,
    outline = Outline,
    outlineVariant = OutlineVariant,
    scrim = ColorTokens.Scrim,
    surfaceBright = ColorTokens.SurfaceBright,
    surfaceContainer = ColorTokens.SurfaceContainer,
    surfaceContainerHigh = ColorTokens.SurfaceContainerHigh,
    surfaceContainerHighest = ColorTokens.SurfaceContainerHighest,
    surfaceContainerLow = ColorTokens.SurfaceContainerLow,
    surfaceContainerLowest = PureWhite,
    surfaceDim = ColorTokens.SurfaceDim,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun PrivateChronoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
