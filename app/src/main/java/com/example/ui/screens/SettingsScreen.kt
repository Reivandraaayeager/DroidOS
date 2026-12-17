package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Lock
import com.example.R
import com.example.domain.model.GridPreset
import com.example.domain.model.IconPackMode
import com.example.domain.model.ThemeMode
import com.example.domain.model.WallpaperMode
import com.example.domain.model.WidgetStyle
import com.example.ui.components.SquircleShape
import com.example.ui.viewmodel.LauncherUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: LauncherUiState,
    onBack: () -> Unit,
    onUpdateCornerRadius: (Float) -> Unit,
    onUpdateIconSize: (Float) -> Unit,
    onUpdateGridPreset: (GridPreset) -> Unit,
    onUpdateShowLabels: (Boolean) -> Unit,
    onUpdateJiggleEnabled: (Boolean) -> Unit,
    onUpdateIconPackMode: (IconPackMode) -> Unit,
    onUpdateUseIosIconPack: (Boolean) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateWallpaperMode: (WallpaperMode, String?) -> Unit,
    onUpdateWidgetStyle: (WidgetStyle) -> Unit,
    onUpdateShowControlCenterPill: (Boolean) -> Unit,
    onOpenHiddenVault: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onSwitchDefaultLauncher: () -> Unit,
    onExitToPhoneHome: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onResetLayout: () -> Unit
) {
    val settings = uiState.settings

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                onUpdateWallpaperMode(WallpaperMode.CUSTOM_PHOTO, uri.toString())
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Launcher Status & Turn Off Control (always accessible at the top)
            SettingsSectionCard(title = "Default Home Launcher") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (uiState.isDefaultLauncher) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                        contentDescription = null,
                        tint = if (uiState.isDefaultLauncher) Color(0xFF34C759) else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.isDefaultLauncher) {
                                "Aero Home is Active as Default"
                            } else {
                                "Running as Preview (Not Default)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (uiState.isDefaultLauncher) {
                                "Turn this off anytime to return to your phone's original home screen."
                            } else {
                                "Set Aero Home as default or exit back to your phone's launcher."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (uiState.isDefaultLauncher) {
                    Button(
                        onClick = onSwitchDefaultLauncher,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_turn_off_launcher_btn")
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Turn Off & Switch Default Launcher")
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onRequestDefaultLauncher,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_set_default_launcher_btn")
                        ) {
                            Text("Set Default")
                        }
                        OutlinedButton(
                            onClick = onExitToPhoneHome,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_exit_to_phone_home_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exit Launcher")
                        }
                    }
                }
            }

            // Live Liquid Glass / Squircle Preview Card
            SettingsSectionCard(title = "Icon Appearance") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    val isLiquid = settings.iconPackMode == IconPackMode.LIQUID_GLASS ||
                        settings.iconPackMode == IconPackMode.LIQUID_CLEAR
                    val previewShape = if (settings.iconPackMode != IconPackMode.ORIGINAL) {
                        SquircleShape(settings.iconCornerRadiusDp.dp)
                    } else {
                        RoundedCornerShape(4.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(settings.iconSizeDp.dp)
                            .clip(previewShape)
                            .background(
                                when (settings.iconPackMode) {
                                    IconPackMode.LIQUID_GLASS -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    IconPackMode.LIQUID_CLEAR -> Color.White.copy(alpha = 0.24f)
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                            .then(
                                if (isLiquid) {
                                    Modifier.border(
                                        width = 1.25.dp,
                                        brush = com.example.ui.components.liquidGlassRimBrush(),
                                        shape = previewShape
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Style: ${settings.iconPackMode.displayName}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Radius ${settings.iconCornerRadiusDp.roundToInt()} dp • Size ${settings.iconSizeDp.roundToInt()} dp",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text("Corner Radius", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.iconCornerRadiusDp,
                    onValueChange = onUpdateCornerRadius,
                    valueRange = 4f..26f,
                    modifier = Modifier.testTag("settings_corner_radius_slider")
                )

                Text("Icon Size", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.iconSizeDp,
                    onValueChange = onUpdateIconSize,
                    valueRange = 44f..72f,
                    modifier = Modifier.testTag("settings_icon_size_slider")
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text("Icon Style", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    IconPackMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.iconPackMode == mode,
                            onClick = { onUpdateIconPackMode(mode) },
                            label = { Text(mode.displayName) },
                            modifier = Modifier.testTag("settings_icon_pack_${mode.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                SettingsToggleRow(
                    title = "iOS-Style Core App Icons",
                    subtitle = "Transform Browser (compass), Phone, Camera, Messages, Settings & more",
                    checked = settings.useIosIconPack,
                    testTag = "settings_toggle_ios_icons",
                    onCheckedChange = onUpdateUseIosIconPack
                )
            }

            // Grid & Behavior
            SettingsSectionCard(title = "Home Screen & Grid") {
                Text("Grid Size", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GridPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.gridPreset == preset,
                            onClick = { onUpdateGridPreset(preset) },
                            label = { Text(preset.displayName) },
                            modifier = Modifier.testTag("settings_grid_${preset.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                SettingsToggleRow(
                    title = "Show App Labels",
                    subtitle = "Display app names underneath icons",
                    checked = settings.showLabels,
                    testTag = "settings_toggle_labels",
                    onCheckedChange = onUpdateShowLabels
                )
                HorizontalDivider()
                SettingsToggleRow(
                    title = "Jiggle Animation",
                    subtitle = "Animate icons during edit mode",
                    checked = settings.jiggleEnabled,
                    testTag = "settings_toggle_jiggle",
                    onCheckedChange = onUpdateJiggleEnabled
                )
            }

            // Widgets & Control Center
            SettingsSectionCard(title = "Widgets & Control Center") {
                Text("Page 1 Widget Layout", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    WidgetStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.widgetStyle == style,
                            onClick = { onUpdateWidgetStyle(style) },
                            label = { Text(style.displayName) },
                            modifier = Modifier.testTag("settings_widget_${style.name}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                SettingsToggleRow(
                    title = "Control Center Quick Button",
                    subtitle = "Show top-right pill button (in addition to top-right swipe down)",
                    checked = settings.showControlCenterPill,
                    testTag = "settings_toggle_cc_pill",
                    onCheckedChange = onUpdateShowControlCenterPill
                )
            }

            // Privacy & Biometric Hidden Apps
            SettingsSectionCard(title = "Privacy & Hidden Apps") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenHiddenVault)
                        .padding(vertical = 8.dp)
                        .testTag("settings_open_hidden_vault_row")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hidden Apps Vault (${uiState.hiddenApps.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Unlock with Biometrics / PIN to launch or unhide apps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Appearance & Wallpaper
            SettingsSectionCard(title = "Theme & Wallpaper") {
                Text("Appearance", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateThemeMode(mode) },
                            label = { Text(mode.displayName) },
                            modifier = Modifier.testTag("settings_theme_${mode.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Wallpaper Source", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = settings.wallpaperMode == WallpaperMode.SYSTEM,
                        onClick = { onUpdateWallpaperMode(WallpaperMode.SYSTEM, null) },
                        label = { Text("System") }
                    )
                    FilterChip(
                        selected = settings.wallpaperMode == WallpaperMode.AERO_ART,
                        onClick = { onUpdateWallpaperMode(WallpaperMode.AERO_ART, null) },
                        label = { Text("Aero Silk") }
                    )
                    FilterChip(
                        selected = settings.wallpaperMode == WallpaperMode.CUSTOM_PHOTO,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Wallpaper,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Photo") }
                    )
                }
            }

            // System Permissions & Layout Reset
            SettingsSectionCard(title = "System & Permissions") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRequestDefaultLauncher)
                        .padding(vertical = 10.dp)
                        .testTag("settings_default_launcher_row")
                ) {
                    Icon(
                        imageVector = if (uiState.isDefaultLauncher) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                        contentDescription = null,
                        tint = if (uiState.isDefaultLauncher) Color(0xFF34C759) else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Default Home App", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (uiState.isDefaultLauncher) "Aero Home is active" else "Tap to set Aero Home as default",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRequestNotificationAccess)
                        .padding(vertical = 10.dp)
                        .testTag("settings_notifications_row")
                ) {
                    Icon(
                        imageVector = if (uiState.isNotificationAccessGranted) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (uiState.isNotificationAccessGranted) Color(0xFF34C759) else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notification Badges", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (uiState.isNotificationAccessGranted) "Live badge counts enabled" else "Tap to grant notification access",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onResetLayout()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_reset_layout_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Home Screen Layout")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
