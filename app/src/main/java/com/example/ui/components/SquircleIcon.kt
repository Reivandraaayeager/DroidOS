package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppRepository
import com.example.domain.model.IconPackMode
import com.example.ui.theme.BadgeRed
import kotlin.math.abs

/**
 * Smooth iOS-inspired continuous-curve squircle shape.
 */
class SquircleShape(private val cornerRadiusDp: Dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radiusPx = with(density) { cornerRadiusDp.toPx() }
            .coerceIn(0f, minOf(size.width, size.height) * 0.48f)

        val w = size.width
        val h = size.height
        val c = radiusPx * 1.18f

        if (radiusPx <= 1f) {
            return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
        }

        val path = Path().apply {
            val r = minOf(c, minOf(w, h) * 0.48f)
            val handle = r * 0.36f

            moveTo(r, 0f)
            lineTo(w - r, 0f)
            cubicTo(w - handle, 0f, w, handle, w, r)
            lineTo(w, h - r)
            cubicTo(w, h - handle, w - handle, h, w - r, h)
            lineTo(r, h)
            cubicTo(handle, h, 0f, h - handle, 0f, h - r)
            lineTo(0f, r)
            cubicTo(0f, handle, handle, 0f, r, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun rememberAppIconBitmap(
    appRepository: AppRepository,
    uniqueKey: String,
    packageName: String,
    activityName: String,
    label: String = "",
    iconPackMode: IconPackMode,
    useIosIconPack: Boolean = true,
    customIconType: com.example.domain.model.CustomIconType? = null,
    customIconValue: String? = null
): ImageBitmap? {
    val keyTag = "${uniqueKey}|${iconPackMode.name}|$useIosIconPack|${customIconType?.name.orEmpty()}|${customIconValue.orEmpty()}"
    val bitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = keyTag
    ) {
        value = appRepository.loadIconBitmap(
            uniqueKey = uniqueKey,
            packageName = packageName,
            activityName = activityName,
            label = label,
            iconPackMode = iconPackMode,
            useIosIconPack = useIosIconPack,
            customIconType = customIconType,
            customIconValue = customIconValue
        )
    }
    return bitmap
}

@Composable
fun jiggleModifier(
    enabled: Boolean,
    animateJiggle: Boolean,
    seedKey: String
): Modifier {
    if (!enabled || !animateJiggle) return Modifier
    val phaseOffset = (abs(seedKey.hashCode()) % 300)
    val transition = rememberInfiniteTransition(label = "jiggle_$seedKey")
    val angle by transition.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 140 + (phaseOffset % 35), easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggle_rot"
    )
    val shiftY by transition.animateFloat(
        initialValue = -0.8f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 165 + (phaseOffset % 25), easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggle_y"
    )
    return Modifier.graphicsLayer {
        rotationZ = angle
        translationY = shiftY
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SquircleAppTile(
    label: String,
    iconBitmap: ImageBitmap?,
    iconSizeDp: Dp,
    cornerRadiusDp: Dp,
    iconPackMode: IconPackMode,
    showLabel: Boolean,
    badgeCount: Int = 0,
    isWorkProfile: Boolean = false,
    isClonedProfile: Boolean = false,
    isEditMode: Boolean = false,
    jiggleAnimationEnabled: Boolean = true,
    seedKey: String = label,
    isDragging: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemoveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isLiquidMode = iconPackMode == IconPackMode.LIQUID_GLASS || iconPackMode == IconPackMode.LIQUID_CLEAR
    val isSquircle = iconPackMode != IconPackMode.ORIGINAL
    val shape = if (isSquircle) {
        SquircleShape(cornerRadiusDp)
    } else {
        RoundedCornerShape(4.dp)
    }

    val jiggle = if (!isDragging) {
        jiggleModifier(isEditMode, jiggleAnimationEnabled, seedKey)
    } else {
        Modifier
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .graphicsLayer {
                alpha = if (isDragging) 0.25f else 1f
            }
            .then(jiggle)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 2.dp, horizontal = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(iconSizeDp + 10.dp)
        ) {
            // App icon container with Liquid Glass or classic squircle styling
            Box(
                modifier = Modifier
                    .size(iconSizeDp)
                    .then(
                        if (isSquircle) {
                            Modifier.shadow(
                                elevation = if (isLiquidMode) 8.dp else 5.dp,
                                shape = shape,
                                ambientColor = Color.Black.copy(alpha = 0.28f),
                                spotColor = Color.Black.copy(alpha = 0.40f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(shape)
                    .background(
                        when (iconPackMode) {
                            IconPackMode.LIQUID_GLASS -> Color.White.copy(alpha = 0.14f)
                            IconPackMode.LIQUID_CLEAR -> Color.White.copy(alpha = 0.18f)
                            IconPackMode.SQUIRCLE_MASK -> Color.White.copy(alpha = 0.92f)
                            IconPackMode.ORIGINAL -> Color.Transparent
                        }
                    )
                    .then(
                        if (isLiquidMode) {
                            Modifier.border(
                                width = 1.25.dp,
                                brush = liquidGlassRimBrush(intensity = 1.08f),
                                shape = shape
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = label.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isLiquidMode) Color.White else Color(0xFF1C1C1E)
                    )
                }

                // Liquid Glass specular convex sheen overlay
                if (isLiquidMode) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Upper curved glass highlight
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.36f),
                                0.26f to Color.White.copy(alpha = 0.12f),
                                0.50f to Color.Transparent,
                                0.85f to Color.Transparent,
                                1.0f to Color.White.copy(alpha = 0.16f)
                            )
                        )
                        // Diagonal specular catchlight flare in top-left corner
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.22f, size.height * 0.16f),
                                radius = size.width * 0.45f
                            ),
                            radius = size.width * 0.45f,
                            center = Offset(size.width * 0.22f, size.height * 0.16f)
                        )
                    }
                }

                if (isWorkProfile || isClonedProfile) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .size(17.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.94f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isClonedProfile) Icons.Rounded.ContentCopy else Icons.Rounded.WorkOutline,
                            contentDescription = if (isClonedProfile) "Cloned app" else "Work profile app",
                            tint = if (isClonedProfile) Color(0xFFFF9500) else Color(0xFF0A84FF),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            // Notification badge (top-right) when not in edit mode
            if (badgeCount > 0 && !isEditMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-1).dp, y = 1.dp)
                        .widthIn(min = 20.dp)
                        .height(20.dp)
                        .shadow(3.dp, CircleShape)
                        .clip(CircleShape)
                        .background(BadgeRed)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // Edit mode remove (-) badge (top-left) with 48dp accessible minimum touch target
            if (isEditMode && onRemoveClick != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-8).dp, y = (-8).dp)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onRemoveClick)
                        .testTag("remove_${seedKey}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFE5E5EA).copy(alpha = 0.95f),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Remove $label from home screen",
                                tint = Color(0xFF1C1C1E),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.65f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}
