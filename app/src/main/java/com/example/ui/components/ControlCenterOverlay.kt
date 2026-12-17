package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.DeviceControlState

@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    controlState: DeviceControlState,
    onDismiss: () -> Unit,
    onWifiClick: () -> Unit,
    onCellularClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onAirplaneClick: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleDnd: () -> Unit,
    onToggleAutoRotate: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenSettings: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 6 },
        exit = fadeOut() + slideOutVertically { -it / 6 }
    ) {
        FrostedGlassSurface(
            shape = RoundedCornerShape(0.dp),
            tintAlpha = 0.56f,
            drawFullScreenBlurredBackdrop = true,
            modifier = Modifier
                .fillMaxSize()
                .testTag("control_center_overlay")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Header: Title + Battery Chip + Close button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Control Center",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )

                    FrostedGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        tintAlpha = 0.28f
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (controlState.battery.isCharging) {
                                    Icons.Rounded.BatteryChargingFull
                                } else {
                                    Icons.Rounded.BatteryStd
                                },
                                contentDescription = "Battery",
                                tint = if (controlState.battery.isCharging) Color(0xFF34C759) else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${controlState.battery.levelPercent}%",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("control_center_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Control Center",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Top Row: 2x2 Connectivity Cluster + Media Player Card
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    // Connectivity 2x2 Cluster
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        tintAlpha = 0.30f,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ControlCircleButton(
                                    icon = Icons.Rounded.AirplanemodeActive,
                                    label = "Airplane",
                                    active = controlState.connectivity.airplaneMode,
                                    activeColor = Color(0xFFFF9500),
                                    onClick = onAirplaneClick,
                                    testTag = "cc_airplane_btn"
                                )
                                ControlCircleButton(
                                    icon = Icons.Rounded.SignalCellularAlt,
                                    label = "Data",
                                    active = controlState.connectivity.cellularConnected,
                                    activeColor = Color(0xFF34C759),
                                    onClick = onCellularClick,
                                    testTag = "cc_cellular_btn"
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ControlCircleButton(
                                    icon = if (controlState.connectivity.wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                    label = "Wi-Fi",
                                    active = controlState.connectivity.wifiEnabled,
                                    activeColor = Color(0xFF0A84FF),
                                    onClick = onWifiClick,
                                    testTag = "cc_wifi_btn"
                                )
                                ControlCircleButton(
                                    icon = if (controlState.connectivity.bluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                                    label = "Bluetooth",
                                    active = controlState.connectivity.bluetoothEnabled,
                                    activeColor = Color(0xFF0A84FF),
                                    onClick = onBluetoothClick,
                                    testTag = "cc_bluetooth_btn"
                                )
                            }
                        }
                    }

                    // Now Playing Media Card
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        tintAlpha = 0.30f,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (controlState.media.albumArt != null) {
                                        Image(
                                            bitmap = controlState.media.albumArt,
                                            contentDescription = "Album Art",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = controlState.media.title,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = controlState.media.artist,
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = onMediaPrevious,
                                    modifier = Modifier.testTag("cc_media_prev_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous track",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = onMediaPlayPause,
                                    modifier = Modifier.testTag("cc_media_play_btn")
                                ) {
                                    Icon(
                                        imageVector = if (controlState.media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (controlState.media.isPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onMediaNext,
                                    modifier = Modifier.testTag("cc_media_next_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next track",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Middle Row: Brightness + Volume Sliders + 2x2 Utility Tiles
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(184.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    // Brightness & Volume Vertical Pill Sliders
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        VerticalGlassSlider(
                            fraction = controlState.screenBrightness,
                            icon = Icons.Rounded.BrightnessHigh,
                            contentDescription = "Screen brightness",
                            onFractionChange = onBrightnessChange,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("cc_brightness_slider")
                        )

                        val volFraction = controlState.mediaVolume.toFloat() / controlState.maxMediaVolume.coerceAtLeast(1)
                        VerticalGlassSlider(
                            fraction = volFraction,
                            icon = Icons.Rounded.VolumeUp,
                            contentDescription = "Media volume",
                            onFractionChange = { f ->
                                val vol = (f * controlState.maxMediaVolume).toInt()
                                onVolumeChange(vol)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("cc_volume_slider")
                        )
                    }

                    // 2x2 Utility Tiles (Flashlight, DND, Rotation Lock, Timer)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            ControlTileButton(
                                icon = if (controlState.isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                label = "Torch",
                                active = controlState.isTorchOn,
                                activeColor = Color(0xFFFFCC00),
                                activeContentColor = Color(0xFF1C1C1E),
                                onClick = onToggleFlashlight,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("cc_torch_btn")
                            )
                            ControlTileButton(
                                icon = Icons.Rounded.DoNotDisturbOn,
                                label = "Focus",
                                active = controlState.isDndActive,
                                activeColor = Color(0xFF5E5CE6),
                                activeContentColor = Color.White,
                                onClick = onToggleDnd,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("cc_dnd_btn")
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            ControlTileButton(
                                icon = if (controlState.isAutoRotate) Icons.Rounded.ScreenRotation else Icons.Rounded.ScreenLockRotation,
                                label = if (controlState.isAutoRotate) "Rotate" else "Locked",
                                active = !controlState.isAutoRotate,
                                activeColor = Color(0xFFFF3B30),
                                activeContentColor = Color.White,
                                onClick = onToggleAutoRotate,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("cc_rotate_btn")
                            )
                            ControlTileButton(
                                icon = Icons.Rounded.Alarm,
                                label = "Alarms",
                                active = false,
                                activeColor = Color(0xFF0A84FF),
                                activeContentColor = Color.White,
                                onClick = {
                                    onDismiss()
                                    onOpenTimer()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("cc_timer_btn")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Footer Row: Storage Pill + Aero Home Settings Quick Jump
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        tintAlpha = 0.28f,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${controlState.availableStorageGb} GB Free",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    FrostedGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        tintAlpha = 0.36f,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clickable {
                                onDismiss()
                                onOpenSettings()
                            }
                            .testTag("cc_aero_settings_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Aero Settings",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Aero Settings",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlCircleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun ControlTileButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    activeContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FrostedGlassSurface(
        shape = RoundedCornerShape(24.dp),
        tintAlpha = if (active) 0.12f else 0.30f,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (active) Modifier.background(activeColor.copy(alpha = 0.92f))
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) activeContentColor else Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = label,
                    color = if (active) activeContentColor else Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun VerticalGlassSlider(
    fraction: Float,
    icon: ImageVector,
    contentDescription: String,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var heightPx by remember { mutableFloatStateOf(1f) }
    val clamped = fraction.coerceIn(0f, 1f)

    FrostedGlassSurface(
        shape = RoundedCornerShape(26.dp),
        tintAlpha = 0.28f,
        modifier = modifier
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = -dragAmount / heightPx
                    onFractionChange((clamped + delta).coerceIn(0.05f, 1f))
                }
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Filled white glass bar from bottom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(clamped)
                    .background(Color.White.copy(alpha = 0.88f))
            )
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (clamped > 0.28f) Color(0xFF1C1C1E) else Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .size(24.dp)
            )
        }
    }
}
