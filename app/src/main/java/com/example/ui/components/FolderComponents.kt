package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Output
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppRepository
import com.example.domain.model.AppCustomization
import com.example.domain.model.FolderAppItem
import com.example.domain.model.HomeItem
import com.example.domain.model.InstalledApp
import com.example.domain.model.LauncherSettings
import com.example.ui.theme.BadgeRed

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderTile(
    folder: HomeItem.AppFolder,
    iconSizeDp: Dp,
    cornerRadiusDp: Dp,
    showLabel: Boolean,
    badgeCounts: Map<String, Int>,
    customizations: Map<String, AppCustomization> = emptyMap(),
    settings: LauncherSettings,
    appRepository: AppRepository,
    isEditMode: Boolean,
    isDragging: Boolean,
    isDropTarget: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemoveFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalBadges = folder.children.sumOf { badgeCounts[it.packageName] ?: 0 }
    val shape = SquircleShape(cornerRadiusDp)
    val jiggle = if (!isDragging) {
        jiggleModifier(isEditMode, settings.jiggleEnabled, folder.id)
    } else {
        Modifier
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .testTag("folder_tile_${folder.id}")
            .graphicsLayerScale(
                alpha = if (isDragging) 0.25f else 1f,
                scale = if (isDropTarget) 1.12f else 1f
            )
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
            FrostedGlassSurface(
                shape = shape,
                tintAlpha = if (isDropTarget) 0.48f else 0.34f,
                modifier = Modifier.size(iconSizeDp)
            ) {
                val previewApps = folder.children.take(4)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (row in 0..1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (col in 0..1) {
                                val idx = row * 2 + col
                                val child = previewApps.getOrNull(idx)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (child != null) {
                                        val custom = customizations[child.uniqueKey]
                                        val bmp = rememberAppIconBitmap(
                                            appRepository = appRepository,
                                            uniqueKey = child.uniqueKey,
                                            packageName = child.packageName,
                                            activityName = child.activityName,
                                            label = custom?.customLabel ?: child.label,
                                            iconPackMode = settings.iconPackMode,
                                            useIosIconPack = settings.useIosIconPack,
                                            customIconType = custom?.customIconType,
                                            customIconValue = custom?.customIconValue
                                        )
                                        val isLiquid = settings.iconPackMode == com.example.domain.model.IconPackMode.LIQUID_GLASS ||
                                            settings.iconPackMode == com.example.domain.model.IconPackMode.LIQUID_CLEAR
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(SquircleShape(cornerRadiusDp * 0.32f))
                                                .background(
                                                    if (isLiquid) Color.White.copy(alpha = 0.16f)
                                                    else Color.White.copy(alpha = 0.85f)
                                                )
                                        ) {
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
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

            if (totalBadges > 0 && !isEditMode) {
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
                        text = if (totalBadges > 99) "99+" else totalBadges.toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            if (isEditMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-8).dp, y = (-8).dp)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onRemoveFolder)
                        .testTag("remove_folder_${folder.id}"),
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
                                contentDescription = "Remove folder ${folder.label}",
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
                text = folder.label,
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
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun Modifier.graphicsLayerScale(alpha: Float, scale: Float): Modifier =
    this.graphicsLayer {
        this.alpha = alpha
        this.scaleX = scale
        this.scaleY = scale
    }

@Composable
fun FolderExpandedModal(
    folder: HomeItem.AppFolder?,
    installedAppsByKey: Map<String, InstalledApp>,
    customizations: Map<String, AppCustomization> = emptyMap(),
    badgeCounts: Map<String, Int>,
    settings: LauncherSettings,
    appRepository: AppRepository,
    isEditMode: Boolean,
    onDismiss: () -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onLaunchChild: (FolderAppItem) -> Unit,
    onMoveChildOut: (String, String) -> Unit
) {
    AnimatedVisibility(
        visible = folder != null,
        enter = fadeIn() + scaleIn(initialScale = 0.86f),
        exit = fadeOut() + scaleOut(targetScale = 0.86f)
    ) {
        if (folder != null) {
            var editingTitle by remember(folder.id) { mutableStateOf(false) }
            var titleDraft by remember(folder.id, folder.label) { mutableStateOf(folder.label) }
            val focusManager = LocalFocusManager.current

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.38f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (editingTitle) {
                                onRenameFolder(folder.id, titleDraft)
                                editingTitle = false
                                focusManager.clearFocus()
                            } else {
                                onDismiss()
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                ) {
                    // Folder title header (tap to rename)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                editingTitle = true
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        if (editingTitle) {
                            BasicTextField(
                                value = titleDraft,
                                onValueChange = { titleDraft = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(Color.White),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        onRenameFolder(folder.id, titleDraft)
                                        editingTitle = false
                                        focusManager.clearFocus()
                                    }
                                ),
                                modifier = Modifier
                                    .widthIn(min = 120.dp, max = 260.dp)
                                    .testTag("folder_rename_input")
                            )
                        } else {
                            Text(
                                text = folder.label,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            IconButton(
                                onClick = { editingTitle = true },
                                modifier = Modifier.testTag("folder_rename_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Rename folder",
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Blurred expanded rounded folder card
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(34.dp),
                        tintAlpha = 0.36f,
                        drawFullScreenBlurredBackdrop = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {} // consume tap inside folder
                            )
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                        ) {
                            items(folder.children, key = { it.id }) { child ->
                                val app = installedAppsByKey[child.uniqueKey]
                                val custom = customizations[child.uniqueKey]
                                val displayLabel = custom?.customLabel?.takeIf { it.isNotBlank() } ?: child.label
                                val bmp = rememberAppIconBitmap(
                                    appRepository = appRepository,
                                    uniqueKey = child.uniqueKey,
                                    packageName = child.packageName,
                                    activityName = child.activityName,
                                    label = displayLabel,
                                    iconPackMode = settings.iconPackMode,
                                    useIosIconPack = settings.useIosIconPack,
                                    customIconType = custom?.customIconType,
                                    customIconValue = custom?.customIconValue
                                )
                                val badge = badgeCounts[child.packageName] ?: 0
                                Box(contentAlignment = Alignment.Center) {
                                    SquircleAppTile(
                                        label = displayLabel,
                                        iconBitmap = bmp,
                                        iconSizeDp = settings.iconSizeDp.dp,
                                        cornerRadiusDp = settings.iconCornerRadiusDp.dp,
                                        iconPackMode = settings.iconPackMode,
                                        showLabel = true,
                                        badgeCount = badge,
                                        isWorkProfile = app?.isWorkProfile == true,
                                        isClonedProfile = app?.isClonedProfile == true,
                                        isEditMode = isEditMode,
                                        jiggleAnimationEnabled = settings.jiggleEnabled,
                                        seedKey = child.id,
                                        onClick = { onLaunchChild(child) },
                                        onLongClick = { onMoveChildOut(folder.id, child.id) },
                                        onRemoveClick = { onMoveChildOut(folder.id, child.id) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isEditMode) "Tap (-) to move an app back to home screen" else "Long-press an app to move it out",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}
