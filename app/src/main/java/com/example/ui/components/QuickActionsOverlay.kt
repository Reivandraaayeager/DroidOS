package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppRepository
import com.example.domain.model.AppCustomization
import com.example.domain.model.HomeItem
import com.example.domain.model.InstalledApp
import com.example.domain.model.LauncherSettings

sealed interface QuickActionTarget {
    data class AppTarget(
        val app: InstalledApp,
        val homeItemId: String? = null
    ) : QuickActionTarget

    data class FolderTarget(
        val folder: HomeItem.AppFolder
    ) : QuickActionTarget
}

@Composable
fun QuickActionsOverlay(
    target: QuickActionTarget?,
    settings: LauncherSettings,
    customizations: Map<String, AppCustomization>,
    appRepository: AppRepository,
    onDismiss: () -> Unit,
    onCustomizeApp: (InstalledApp) -> Unit,
    onHideApp: (InstalledApp) -> Unit,
    onRemoveFromHome: (String) -> Unit,
    onEnterEditMode: () -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onUninstallApp: (InstalledApp) -> Unit,
    onOpenFolder: (String) -> Unit
) {
    AnimatedVisibility(
        visible = target != null,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f)
    ) {
        if (target != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("quick_actions_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(min = 240.dp, max = 300.dp)
                        .padding(horizontal = 24.dp)
                ) {
                    when (target) {
                        is QuickActionTarget.AppTarget -> {
                            val app = target.app
                            val custom = customizations[app.uniqueKey]
                            val displayLabel = custom?.customLabel?.takeIf { it.isNotBlank() } ?: app.label
                            val bmp = rememberAppIconBitmap(
                                appRepository = appRepository,
                                uniqueKey = app.uniqueKey,
                                packageName = app.packageName,
                                activityName = app.activityName,
                                label = displayLabel,
                                iconPackMode = settings.iconPackMode,
                                useIosIconPack = settings.useIosIconPack,
                                customIconType = custom?.customIconType,
                                customIconValue = custom?.customIconValue
                            )
                            SquircleAppTile(
                                label = displayLabel,
                                iconBitmap = bmp,
                                iconSizeDp = 72.dp,
                                cornerRadiusDp = (settings.iconCornerRadiusDp * 1.15f).dp,
                                iconPackMode = settings.iconPackMode,
                                showLabel = true,
                                isWorkProfile = app.isWorkProfile,
                                isClonedProfile = app.isClonedProfile,
                                onClick = onDismiss,
                                onLongClick = {}
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            FrostedGlassSurface(
                                shape = RoundedCornerShape(22.dp),
                                tintAlpha = 0.56f,
                                drawFullScreenBlurredBackdrop = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {}
                                    )
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    QuickActionRow(
                                        title = "Customize Icon & Name",
                                        icon = Icons.Rounded.Palette,
                                        testTag = "qa_customize_btn",
                                        onClick = {
                                            onDismiss()
                                            onCustomizeApp(app)
                                        }
                                    )
                                    QuickMenuDivider()
                                    QuickActionRow(
                                        title = "Hide & Lock App",
                                        icon = Icons.Rounded.Lock,
                                        testTag = "qa_hide_btn",
                                        onClick = {
                                            onDismiss()
                                            onHideApp(app)
                                        }
                                    )
                                    QuickMenuDivider()
                                    if (target.homeItemId != null) {
                                        QuickActionRow(
                                            title = "Remove from Home",
                                            icon = Icons.Rounded.RemoveCircleOutline,
                                            testTag = "qa_remove_btn",
                                            onClick = {
                                                onDismiss()
                                                onRemoveFromHome(target.homeItemId)
                                            }
                                        )
                                        QuickMenuDivider()
                                    }
                                    QuickActionRow(
                                        title = "Edit Home Screen",
                                        icon = Icons.Rounded.Apps,
                                        testTag = "qa_edit_home_btn",
                                        onClick = {
                                            onDismiss()
                                            onEnterEditMode()
                                        }
                                    )
                                    QuickMenuDivider()
                                    QuickActionRow(
                                        title = "App Info",
                                        icon = Icons.Rounded.Info,
                                        testTag = "qa_app_info_btn",
                                        onClick = {
                                            onDismiss()
                                            onOpenAppInfo(app)
                                        }
                                    )
                                    QuickMenuDivider()
                                    QuickActionRow(
                                        title = "Uninstall",
                                        icon = Icons.Rounded.DeleteOutline,
                                        tint = Color(0xFFFF453A),
                                        testTag = "qa_uninstall_btn",
                                        onClick = {
                                            onDismiss()
                                            onUninstallApp(app)
                                        }
                                    )
                                }
                            }
                        }

                        is QuickActionTarget.FolderTarget -> {
                            val folder = target.folder
                            FolderTile(
                                folder = folder,
                                iconSizeDp = 72.dp,
                                cornerRadiusDp = (settings.iconCornerRadiusDp * 1.15f).dp,
                                showLabel = true,
                                badgeCounts = emptyMap(),
                                settings = settings,
                                appRepository = appRepository,
                                isEditMode = false,
                                isDragging = false,
                                isDropTarget = false,
                                onClick = {
                                    onDismiss()
                                    onOpenFolder(folder.id)
                                },
                                onLongClick = {},
                                onRemoveFolder = {}
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            FrostedGlassSurface(
                                shape = RoundedCornerShape(22.dp),
                                tintAlpha = 0.56f,
                                drawFullScreenBlurredBackdrop = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    QuickActionRow(
                                        title = "Rename Folder",
                                        icon = Icons.Rounded.Edit,
                                        testTag = "qa_rename_folder_btn",
                                        onClick = {
                                            onDismiss()
                                            onOpenFolder(folder.id)
                                        }
                                    )
                                    QuickMenuDivider()
                                    QuickActionRow(
                                        title = "Edit Home Screen",
                                        icon = Icons.Rounded.Apps,
                                        testTag = "qa_edit_home_btn",
                                        onClick = {
                                            onDismiss()
                                            onEnterEditMode()
                                        }
                                    )
                                    QuickMenuDivider()
                                    QuickActionRow(
                                        title = "Remove Folder",
                                        icon = Icons.Rounded.RemoveCircleOutline,
                                        tint = Color(0xFFFF453A),
                                        testTag = "qa_remove_folder_btn",
                                        onClick = {
                                            onDismiss()
                                            onRemoveFromHome(folder.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    title: String,
    icon: ImageVector,
    tint: Color = Color.White,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(testTag)
    ) {
        Text(
            text = title,
            color = tint,
            style = MaterialTheme.typography.bodyLarge,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = tint.copy(alpha = 0.9f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun QuickMenuDivider() {
    HorizontalDivider(color = Color.White.copy(alpha = 0.16f), thickness = 0.8.dp)
}
