package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.example.data.repository.AppRepository
import com.example.domain.model.AppCustomization
import com.example.domain.model.HomeItem
import com.example.domain.model.InstalledApp
import com.example.domain.model.LauncherSettings

@Composable
fun DockBar(
    dockItems: List<HomeItem.AppShortcut>,
    installedAppsByKey: Map<String, InstalledApp>,
    customizations: Map<String, AppCustomization> = emptyMap(),
    badgeCounts: Map<String, Int>,
    settings: LauncherSettings,
    appRepository: AppRepository,
    isEditMode: Boolean,
    draggingItemId: String?,
    onLaunchApp: (HomeItem.AppShortcut) -> Unit,
    onEnterEditMode: () -> Unit,
    onRemoveFromDock: (String) -> Unit,
    onItemBoundsChanged: (String, Rect) -> Unit,
    onDockBoundsChanged: (Rect) -> Unit,
    onStartDrag: (HomeItem, Rect) -> Unit,
    onQuickAction: ((HomeItem.AppShortcut) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val itemBounds = androidx.compose.runtime.remember { mutableMapOf<String, Rect>() }

    FrostedGlassSurface(
        shape = RoundedCornerShape(30.dp),
        tintAlpha = 0.34f,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .onGloballyPositioned { coords ->
                onDockBoundsChanged(coords.boundsInRoot())
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dockItems.isEmpty()) {
                Box(modifier = Modifier.weight(1f))
            } else {
                dockItems.forEach { shortcut ->
                    val app = installedAppsByKey[shortcut.uniqueKey]
                    val custom = customizations[shortcut.uniqueKey]
                    val displayLabel = custom?.customLabel?.takeIf { it.isNotBlank() } ?: shortcut.label
                    val bitmap = rememberAppIconBitmap(
                        appRepository = appRepository,
                        uniqueKey = shortcut.uniqueKey,
                        packageName = shortcut.packageName,
                        activityName = shortcut.activityName,
                        label = displayLabel,
                        iconPackMode = settings.iconPackMode,
                        useIosIconPack = settings.useIosIconPack,
                        customIconType = custom?.customIconType,
                        customIconValue = custom?.customIconValue
                    )
                    val badge = badgeCounts[shortcut.packageName] ?: 0
                    val isBeingDragged = draggingItemId == shortcut.id

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInRoot()
                                itemBounds[shortcut.id] = b
                                onItemBoundsChanged(shortcut.id, b)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        SquircleAppTile(
                            label = displayLabel,
                            iconBitmap = bitmap,
                            iconSizeDp = settings.iconSizeDp.dp,
                            cornerRadiusDp = settings.iconCornerRadiusDp.dp,
                            iconPackMode = settings.iconPackMode,
                            showLabel = false, // iOS dock hides labels cleanly
                            badgeCount = badge,
                            isWorkProfile = app?.isWorkProfile == true,
                            isClonedProfile = app?.isClonedProfile == true,
                            isEditMode = isEditMode,
                            jiggleAnimationEnabled = settings.jiggleEnabled,
                            seedKey = shortcut.id,
                            isDragging = isBeingDragged,
                            testTag = "dock_item_${shortcut.packageName}",
                            onClick = {
                                if (!isEditMode) {
                                    onLaunchApp(shortcut)
                                }
                            },
                            onLongClick = {
                                if (!isEditMode && onQuickAction != null) {
                                    onQuickAction(shortcut)
                                } else {
                                    val b = itemBounds[shortcut.id] ?: Rect.Zero
                                    if (!isEditMode) {
                                        onEnterEditMode()
                                    }
                                    onStartDrag(shortcut, b)
                                }
                            },
                            onRemoveClick = { onRemoveFromDock(shortcut.id) }
                        )
                    }
                }
            }
        }
    }
}
