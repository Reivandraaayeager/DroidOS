package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode

data class WallpaperBackdropState(
    val painter: Painter? = null,
    val bitmap: ImageBitmap? = null,
    val isDarkTheme: Boolean = false
)

val LocalWallpaperBackdrop = staticCompositionLocalOf { WallpaperBackdropState() }

@Composable
fun shouldUseDarkGlass(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

/**
 * Liquid Glass optical refraction rim brush (bright top-left catchlight,
 * subtle cyan/lavender optical dispersion, and soft bottom-right bounce).
 */
fun liquidGlassRimBrush(darkGlass: Boolean = false, intensity: Float = 1f): Brush {
    val a = intensity.coerceIn(0.4f, 1.2f)
    return Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Color.White.copy(alpha = (0.82f * a).coerceAtMost(0.95f)),
            0.24f to Color(0xFFBDEEFF).copy(alpha = if (darkGlass) 0.36f else 0.48f),
            0.50f to Color.White.copy(alpha = if (darkGlass) 0.08f else 0.14f),
            0.78f to Color(0xFFE0D4FF).copy(alpha = if (darkGlass) 0.24f else 0.34f),
            1.00f to Color.White.copy(alpha = if (darkGlass) 0.46f else 0.62f)
        ),
        start = Offset.Zero,
        end = Offset(600f, 600f)
    )
}

/**
 * Renders a Liquid Glass translucent refractive surface:
 * - On Android 12+ (API 31+) when an in-app wallpaper layer is available, applies real RenderEffect blur.
 * - Adds multi-stop optical specular rim + convex top meniscus highlight + subtle bottom bounce.
 * - On older Android versions (or live system wallpaper without pixel access),
 *   falls back cleanly to a luminous translucent glass scrim + specular refraction border.
 */
@Composable
fun FrostedGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    blurRadius: Dp = 32.dp,
    darkGlass: Boolean = LocalWallpaperBackdrop.current.isDarkTheme,
    tintAlpha: Float = if (darkGlass) 0.38f else 0.24f,
    drawFullScreenBlurredBackdrop: Boolean = false,
    showShadow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val backdrop = LocalWallpaperBackdrop.current
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }

    val baseTint = if (darkGlass) {
        Color(0xFF141824).copy(alpha = tintAlpha)
    } else {
        Color(0xFFF6F8FF).copy(alpha = tintAlpha)
    }

    val rimBrush = liquidGlassRimBrush(darkGlass = darkGlass)

    Box(
        modifier = modifier
            .then(
                if (showShadow) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.24f),
                        spotColor = Color.Black.copy(alpha = 0.34f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(baseTint)
            .drawBehind {
                // Top liquid meniscus highlight
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (darkGlass) 0.16f else 0.30f),
                        0.38f to Color.White.copy(alpha = 0.03f),
                        0.75f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = if (darkGlass) 0.06f else 0.12f)
                    )
                )
            }
            .border(width = 1.1.dp, brush = rimBrush, shape = shape)
    ) {
        if (drawFullScreenBlurredBackdrop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    renderEffect = RenderEffect.createBlurEffect(
                        blurPx,
                        blurPx,
                        Shader.TileMode.CLAMP
                    ).asComposeRenderEffect()
                }

            when {
                backdrop.bitmap != null -> {
                    Image(
                        bitmap = backdrop.bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = blurModifier
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(baseTint.copy(alpha = tintAlpha * 0.88f))
                    )
                }
                backdrop.painter != null -> {
                    Image(
                        painter = backdrop.painter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = blurModifier
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(baseTint.copy(alpha = tintAlpha * 0.88f))
                    )
                }
            }
        }
        content()
    }
}
