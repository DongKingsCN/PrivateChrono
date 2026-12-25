package com.privatechrono.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.privatechrono.app.data.ThemeMode

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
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

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF2B7DB),
    onPrimary = Color(0xFF4D1E3F),
    primaryContainer = Color(0xFF643355),
    onPrimaryContainer = Color(0xFFFFD8EE),
    inversePrimary = Color(0xFF7A3E65),
    secondary = Color(0xFFF3B5CA),
    onSecondary = Color(0xFF4B1228),
    secondaryContainer = Color(0xFF633046),
    onSecondaryContainer = Color(0xFFFFD8E4),
    tertiary = Color(0xFFF4C27A),
    onTertiary = Color(0xFF442800),
    tertiaryContainer = Color(0xFF5E3B0A),
    onTertiaryContainer = Color(0xFFFFE2C2),
    background = Color(0xFF100B16),
    onBackground = Color(0xFFF4E7EF),
    surface = Color(0xFF14101C),
    onSurface = Color(0xFFF4E7EF),
    surfaceVariant = Color(0xFF2B2133),
    onSurfaceVariant = Color(0xFFD9C6D1),
    surfaceTint = Color(0xFFF2B7DB),
    inverseSurface = Color(0xFFF4E7EF),
    inverseOnSurface = Color(0xFF342A34),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF9E8995),
    outlineVariant = Color(0xFF4E3F4A),
    scrim = Color.Black,
    surfaceBright = Color(0xFF3A2B40),
    surfaceContainer = Color(0xFF1F1727),
    surfaceContainerHigh = Color(0xFF2A2034),
    surfaceContainerHighest = Color(0xFF372B42),
    surfaceContainerLow = Color(0xFF1A1322),
    surfaceContainerLowest = Color(0xFF0D0812),
    surfaceDim = Color(0xFF100B16),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun PrivateChronoTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    val isDark = themeMode == ThemeMode.DARK
    val colors = if (isDark) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = colors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
