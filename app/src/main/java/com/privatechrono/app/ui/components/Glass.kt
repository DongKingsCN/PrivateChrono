package com.privatechrono.app.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.privatechrono.app.ui.theme.LocalIsDarkTheme
import com.styropyr0.prismal.PrismalBackdrop
import com.styropyr0.prismal.drawPrismalGlass
import com.styropyr0.prismal.effects.PrismalAdaptiveTuning
import com.styropyr0.prismal.effects.applyPrismalGlassEffects
import com.styropyr0.prismal.shapes.PrismalRoundedRectangle
import com.styropyr0.prismal.sources.prismalGlassLayer
import com.styropyr0.prismal.sources.rememberPrismalGlassLayer
import com.styropyr0.prismal.specular.PrismalSpecular

/** Null on API 24; the glass controls fall back to translucent Compose surfaces there. */
val LocalPrismalBackdrop = staticCompositionLocalOf<PrismalBackdrop?> { null }

/**
 * Full-screen backdrop for all glass surfaces. The ambient wallpaper is recorded into
 * one Prismal layer; glass panels sample that layer instead of blurring the whole page.
 * On API 24 the same wallpaper is drawn without Prismal and every control uses its
 * inexpensive frosted fallback.
 */
@Composable
fun GlassBackdrop(content: @Composable () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
        PrismalBackdropHost(content)
    } else {
        Box(Modifier.fillMaxSize()) {
            AmbientWallpaper(Modifier.fillMaxSize())
            content()
        }
    }
}

@Composable
private fun PrismalBackdropHost(content: @Composable () -> Unit) {
    val backdrop = rememberPrismalGlassLayer()
    Box(Modifier.fillMaxSize()) {
        AmbientWallpaper(
            modifier = Modifier
                .fillMaxSize()
                .prismalGlassLayer(backdrop),
        )
        CompositionLocalProvider(LocalPrismalBackdrop provides backdrop) {
            content()
        }
    }
}

@Composable
private fun AmbientWallpaper(modifier: Modifier) {
    val dark = LocalIsDarkTheme.current
    Canvas(modifier) {
        if (dark) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF090613),
                        Color(0xFF1A102B),
                        Color(0xFF0B1222),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            drawGlow(
                color = Color(0xFF6D4DFF),
                center = Offset(size.width * 0.12f, size.height * 0.12f),
                radius = size.width * 0.74f,
                alpha = 0.34f,
            )
            drawGlow(
                color = Color(0xFFC35DFF),
                center = Offset(size.width * 0.88f, size.height * 0.30f),
                radius = size.width * 0.58f,
                alpha = 0.22f,
            )
            drawGlow(
                color = Color(0xFF3088FF),
                center = Offset(size.width * 0.44f, size.height * 0.92f),
                radius = size.width * 0.70f,
                alpha = 0.20f,
            )
            val stars = listOf(
                Triple(0.12f, 0.18f, 1.2f),
                Triple(0.28f, 0.08f, 1.0f),
                Triple(0.44f, 0.20f, 0.9f),
                Triple(0.62f, 0.11f, 1.1f),
                Triple(0.80f, 0.22f, 0.8f),
                Triple(0.92f, 0.10f, 1.2f),
                Triple(0.18f, 0.46f, 0.8f),
                Triple(0.74f, 0.52f, 0.9f),
                Triple(0.90f, 0.68f, 0.7f),
                Triple(0.08f, 0.78f, 0.9f),
                Triple(0.50f, 0.74f, 0.7f),
            )
            stars.forEachIndexed { index, (x, y, r) ->
                drawCircle(
                    color = Color.White.copy(alpha = if (index % 3 == 0) 0.38f else 0.20f),
                    radius = r.dp.toPx(),
                    center = Offset(size.width * x, size.height * y),
                )
            }
        } else {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFF8F3),
                        Color(0xFFF5ECFF),
                        Color(0xFFEDF5FF),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            drawGlow(
                color = Color(0xFFFFC7DD),
                center = Offset(size.width * 0.10f, size.height * 0.18f),
                radius = size.width * 0.74f,
                alpha = 0.52f,
            )
            drawGlow(
                color = Color(0xFFC9B8FF),
                center = Offset(size.width * 0.88f, size.height * 0.38f),
                radius = size.width * 0.68f,
                alpha = 0.42f,
            )
            drawGlow(
                color = Color(0xFFB6E2FF),
                center = Offset(size.width * 0.45f, size.height * 0.95f),
                radius = size.width * 0.68f,
                alpha = 0.38f,
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlow(
    color: Color,
    center: Offset,
    radius: Float,
    alpha: Float,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = alpha),
                color.copy(alpha = alpha * 0.42f),
                Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

@Composable
private fun glassLayerModifier(
    backdrop: PrismalBackdrop?,
    cornerRadius: Dp,
): Modifier? {
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return null
    val density = LocalDensity.current
    return Modifier.drawPrismalGlass(
        backdrop = backdrop,
        shape = { PrismalRoundedRectangle(cornerRadius) },
        effects = {
            applyPrismalGlassEffects(
                density = density,
                adaptiveLuminance = false,
                luminance = 0.5f,
                blurRadiusPx = with(density) { 6.dp.toPx() },
                refractionHeightPx = with(density) { 8.dp.toPx() },
                refractionAmountPx = with(density) { 10.dp.toPx() },
                depthEffect = false,
                chromaticAberration = 0f,
                useVibrancy = true,
                adaptiveTuning = PrismalAdaptiveTuning.Subtle,
            )
        },
        // A plain rim keeps the shader budget low; refraction remains AGSL-only on API 33+.
        specular = { PrismalSpecular.Plain.copy(alpha = 0.55f) },
        depthShadow = null,
    )
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    tint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val backdrop = LocalPrismalBackdrop.current
    val resolvedTint = tint ?: MaterialTheme.colorScheme.surface.copy(
        alpha = if (dark) 0.74f else 0.68f,
    )
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
    val glass = glassLayerModifier(backdrop, cornerRadius)
    val surface = if (glass == null) {
        base
            .background(resolvedTint.copy(alpha = resolvedTint.alpha.coerceAtLeast(0.86f)))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.48f), shape)
    } else {
        base
            .then(glass)
            .background(resolvedTint)
    }
    val clickable = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = surface
            .then(clickable)
            .padding(contentPadding),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 22.dp,
    tint: Color? = null,
    contentColor: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val backdrop = LocalPrismalBackdrop.current
    val resolvedTint = tint ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.84f)
    val resolvedContent = contentColor ?: MaterialTheme.colorScheme.onPrimary
    val base = modifier
        .heightIn(min = 54.dp)
        .clip(shape)
    val glass = glassLayerModifier(backdrop, cornerRadius)
    val surface = if (glass == null) {
        base
            .background(resolvedTint.copy(alpha = resolvedTint.alpha.coerceAtLeast(0.90f)))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f), shape)
    } else {
        base
            .then(glass)
            .background(resolvedTint)
    }

    Box(
        modifier = surface
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedContent) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                content = content,
            )
        }
    }
}

/**
 * Compose Dialog with a full-screen scrim and one GlassPanel. The Dialog inherits the
 * activity's FLAG_SECURE policy, so supplement details remain protected from capture.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f))
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onDismissRequest,
                )
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.93f,
                    animationSpec = tween(180),
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    GlassPanel(
                        modifier = modifier,
                        cornerRadius = 30.dp,
                        tint = MaterialTheme.colorScheme.surface.copy(
                            alpha = if (LocalIsDarkTheme.current) 0.92f else 0.90f,
                        ),
                        contentPadding = PaddingValues(22.dp),
                        content = content,
                    )
                }
            }
        }
    }
}
