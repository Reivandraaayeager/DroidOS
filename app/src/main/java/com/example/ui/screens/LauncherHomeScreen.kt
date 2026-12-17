package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppRepository
import com.example.data.repository.DeviceControlRepository
import com.example.data.repository.LayoutRepository
import com.example.domain.model.AppCategory
import com.example.domain.model.CustomIconType
import com.example.domain.model.HomeItem
import com.example.domain.model.HomePage
import com.example.domain.model.InstalledApp
import com.example.ui.components.AppLibraryScreen
import com.example.ui.components.ControlCenterOverlay
import com.example.ui.components.CustomizeAppSheet
import com.example.ui.components.DockBar
import com.example.ui.components.FolderExpandedModal
import com.example.ui.components.FolderTile
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.HiddenVaultModal
import com.example.ui.components.HomeTopWidgetSection
import com.example.ui.components.QuickActionTarget
import com.example.ui.components.QuickActionsOverlay
import com.example.ui.components.SpotlightSearchOverlay
import com.example.ui.components.SquircleAppTile
import com.example.ui.components.rememberAppIconBitmap
import com.example.ui.viewmodel.LauncherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherHomeScreen(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    deviceControlRepository: DeviceControlRepository,
    homePageRequest: Int,
    onLaunchShortcut: (HomeItem.AppShortcut, android.graphics.Rect?) -> Unit,
    onLaunchApp: (InstalledApp, android.graphics.Rect?) -> Unit,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onRemoveHomeItem: (String) -> Unit,
    onMoveItemToPageSlot: (String, Int, Int) -> Unit,
    onMoveItemToDock: (String, Int) -> Unit,
    onCombineIntoFolder: (String, String) -> Unit,
    onOpenFolder: (String?) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onLaunchFolderChild: (com.example.domain.model.FolderAppItem) -> Unit,
    onMoveChildOutOfFolder: (String, String) -> Unit,
    onAddAppToHome: (InstalledApp) -> Unit,
    onDuplicateAppToHome: (InstalledApp) -> Unit = onAddAppToHome,
    onOpenSpotlight: () -> Unit,
    onCloseSpotlight: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onCloseControlCenter: () -> Unit,
    onRequestHiddenVault: () -> Unit,
    onCloseHiddenVault: () -> Unit,
    onHideApp: (InstalledApp) -> Unit,
    onUnhideApp: (InstalledApp) -> Unit,
    onSaveAppCustomization: (String, String?, CustomIconType?, String?, String) -> Unit,
    onOpenClockApp: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onAdjustBrightness: (Float) -> Unit,
    onOpenSettings: () -> Unit
) {
    val homePages = uiState.pages
    val totalPagerCount = homePages.size + 1 // final page is App Library
    val appLibraryPageIndex = homePages.size

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { totalPagerCount }
    )
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val context = LocalContext.current

    // Respond to Home button / onNewIntent requests
    LaunchedEffect(homePageRequest) {
        if (homePageRequest > 0 && pagerState.currentPage != 0) {
            pagerState.animateScrollToPage(
                page = 0,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    // Zoom-in launch animation state
    var isLaunchingZoom by remember { mutableStateOf(false) }
    val launchScale by animateFloatAsState(
        targetValue = if (isLaunchingZoom) 1.14f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "launch_zoom_scale"
    )
    val launchAlpha by animateFloatAsState(
        targetValue = if (isLaunchingZoom) 0.35f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "launch_zoom_alpha"
    )

    fun triggerZoomLaunch(action: () -> Unit) {
        coroutineScope.launch {
            isLaunchingZoom = true
            delay(110)
            action()
            delay(280)
            isLaunchingZoom = false
        }
    }

    // Quick Actions (Haptic Touch) & Customize Sheet state
    var quickActionTarget by remember { mutableStateOf<QuickActionTarget?>(null) }
    var customizingApp by remember { mutableStateOf<InstalledApp?>(null) }

    // Drag-and-drop tracking state
    var draggingItem by remember { mutableStateOf<HomeItem?>(null) }
    var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var pendingDragItem by remember { mutableStateOf<HomeItem?>(null) }
    var pendingDragOrigin by remember { mutableStateOf(Offset.Zero) }
    var pendingDragAccum by remember { mutableStateOf(Offset.Zero) }

    var rootBounds by remember { mutableStateOf(Rect.Zero) }
    var dockBounds by remember { mutableStateOf(Rect.Zero) }
    val itemBoundsMap = remember { mutableStateMapOf<String, Rect>() }
    val slotBoundsMap = remember { mutableStateMapOf<Pair<Int, Int>, Rect>() }

    val edgeZonePx = with(density) { 48.dp.toPx() }
    val folderSnapThresholdPx = with(density) { 28.dp.toPx() }
    val dragStartThresholdPx = with(density) { 14.dp.toPx() }

    // Identify if dragged app hovers over another icon/folder to create/join folder
    val hoveredFolderTargetId: String? = remember(
        draggingItem,
        dragPointerRoot,
        pagerState.currentPage,
        uiState.pages
    ) {
        val dragged = draggingItem
        if (dragged == null || dragged !is HomeItem.AppShortcut || pagerState.currentPage >= homePages.size) {
            null
        } else {
            val currentItems = homePages.getOrNull(pagerState.currentPage)?.items.orEmpty()
            currentItems.firstOrNull { candidate ->
                if (candidate.id == dragged.id) return@firstOrNull false
                val b = itemBoundsMap[candidate.id] ?: return@firstOrNull false
                val dist = hypot(
                    (dragPointerRoot.x - b.center.x).toDouble(),
                    (dragPointerRoot.y - b.center.y).toDouble()
                )
                dist < folderSnapThresholdPx
            }?.id
        }
    }

    // Edge-dwell page switching while dragging
    var edgeDwellDirection by remember { mutableIntStateOf(0) }
    LaunchedEffect(draggingItem, dragPointerRoot, rootBounds) {
        val dragged = draggingItem
        edgeDwellDirection = if (dragged != null && rootBounds.width > 0f) {
            when {
                dragPointerRoot.x < rootBounds.left + edgeZonePx -> -1
                dragPointerRoot.x > rootBounds.right - edgeZonePx -> 1
                else -> 0
            }
        } else {
            0
        }
    }

    LaunchedEffect(edgeDwellDirection) {
        if (edgeDwellDirection != 0 && draggingItem != null) {
            delay(480)
            val targetPage = (pagerState.currentPage + edgeDwellDirection)
                .coerceIn(0, homePages.lastIndex.coerceAtLeast(0))
            if (targetPage != pagerState.currentPage) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }

    fun finishDrag() {
        val dragged = draggingItem ?: return
        val dropPoint = dragPointerRoot
        val currentPage = pagerState.currentPage.coerceIn(0, homePages.lastIndex.coerceAtLeast(0))

        val folderTarget = hoveredFolderTargetId
        if (folderTarget != null && dragged is HomeItem.AppShortcut) {
            onCombineIntoFolder(dragged.id, folderTarget)
            draggingItem = null
            return
        }

        if (!dockBounds.isEmpty && dockBounds.contains(dropPoint) && dragged is HomeItem.AppShortcut) {
            val dockSlots = 4
            val slotWidth = dockBounds.width / dockSlots
            val dockIdx = ((dropPoint.x - dockBounds.left) / slotWidth).toInt().coerceIn(0, 3)
            onMoveItemToDock(dragged.id, dockIdx)
            draggingItem = null
            return
        }

        val pageSlots = slotBoundsMap.filterKeys { it.first == currentPage }
        val nearestSlot = pageSlots.minByOrNull { (_, rect) ->
            hypot((dropPoint.x - rect.center.x).toDouble(), (dropPoint.y - rect.center.y).toDouble())
        }?.key?.second

        if (nearestSlot != null) {
            onMoveItemToPageSlot(dragged.id, currentPage, nearestSlot)
        }
        draggingItem = null
    }

    fun resolveShortcutAsApp(shortcut: HomeItem.AppShortcut): InstalledApp {
        return uiState.rawInstalledAppsByKey[shortcut.uniqueKey]
            ?: uiState.installedAppsByKey[shortcut.uniqueKey]
            ?: InstalledApp(
                packageName = shortcut.packageName,
                activityName = shortcut.activityName,
                label = shortcut.label,
                category = AppCategory.OTHER,
                userSerialNumber = shortcut.userSerialNumber
            )
    }

    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    var verticalDragAccum by remember { mutableFloatStateOf(0f) }
    var ignoreSwipeDown by remember { mutableStateOf(false) }
    var isTopRightSwipe by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootBounds = it.boundsInRoot() }
            .graphicsLayer {
                scaleX = launchScale
                scaleY = launchScale
                alpha = launchAlpha
            }
            .pointerInput(
                uiState.isEditMode,
                uiState.isSpotlightOpen,
                uiState.isControlCenterOpen,
                uiState.isHiddenVaultOpen,
                uiState.openFolderId,
                pagerState.currentPage,
                rootBounds.width
            ) {
                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        verticalDragAccum = 0f
                        // Preserve system status-bar pull-down near very top edge
                        val veryTopEdge = startOffset.y < statusBarTopPx + with(density) { 26.dp.toPx() }
                        ignoreSwipeDown = veryTopEdge
                        isTopRightSwipe = rootBounds.width > 0f &&
                            startOffset.x >= rootBounds.width * 0.58f &&
                            startOffset.y <= statusBarTopPx + with(density) { 170.dp.toPx() }
                    },
                    onVerticalDrag = { _, dragAmount ->
                        val modalOpen = uiState.isSpotlightOpen ||
                            uiState.isControlCenterOpen ||
                            uiState.isHiddenVaultOpen ||
                            uiState.openFolderId != null ||
                            quickActionTarget != null
                        if (!ignoreSwipeDown &&
                            !uiState.isEditMode &&
                            !modalOpen &&
                            pagerState.currentPage < appLibraryPageIndex
                        ) {
                            verticalDragAccum += dragAmount
                            if (verticalDragAccum > with(density) { 44.dp.toPx() }) {
                                if (isTopRightSwipe) {
                                    onOpenControlCenter()
                                } else {
                                    onOpenSpotlight()
                                }
                                verticalDragAccum = 0f
                            }
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: either Edit Mode actions OR subtle Control Center quick pill in top-right
            if (uiState.isEditMode && pagerState.currentPage < appLibraryPageIndex) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        tintAlpha = 0.38f,
                        modifier = Modifier
                            .clickable(onClick = onOpenSettings)
                            .testTag("edit_mode_settings_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Customize",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    FrostedGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        tintAlpha = 0.44f,
                        modifier = Modifier
                            .clickable(onClick = onExitEditMode)
                            .testTag("edit_mode_done_btn")
                    ) {
                        Text(
                            text = "Done",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                }
            } else if (uiState.settings.showControlCenterPill && pagerState.currentPage < appLibraryPageIndex) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenControlCenter)
                            .testTag("home_control_center_pill"),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        FrostedGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tintAlpha = 0.24f
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Open Control Center",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${uiState.deviceControl.battery.levelPercent}%",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Main Pager: Home Pages + App Library
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = draggingItem == null && quickActionTarget == null,
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapPositionalThreshold = 0.32f
                    ),
                    modifier = Modifier.fillMaxSize()
                ) { pageIdx ->
                    if (pageIdx == appLibraryPageIndex) {
                        AppLibraryScreen(
                            installedApps = uiState.installedApps,
                            customizations = uiState.customizations,
                            hiddenAppCount = uiState.hiddenApps.size,
                            badgeCounts = uiState.badgeCounts,
                            settings = uiState.settings,
                            appRepository = appRepository,
                            onLaunchApp = { app ->
                                triggerZoomLaunch { onLaunchApp(app, null) }
                            },
                            onAddToHome = onAddAppToHome,
                            onDuplicateToHome = onDuplicateAppToHome,
                            onCustomizeApp = { app ->
                                customizingApp = uiState.rawInstalledAppsByKey[app.uniqueKey] ?: app
                            },
                            onHideApp = onHideApp,
                            onOpenHiddenVault = onRequestHiddenVault,
                            onOpenSettings = onOpenSettings
                        )
                    } else {
                        val pageData = homePages.getOrNull(pageIdx) ?: HomePage(pageIdx, emptyList())
                        HomeGridPage(
                            page = pageData,
                            uiState = uiState,
                            appRepository = appRepository,
                            draggingItemId = draggingItem?.id,
                            hoveredFolderTargetId = hoveredFolderTargetId,
                            onLaunchShortcut = { shortcut, rect ->
                                triggerZoomLaunch { onLaunchShortcut(shortcut, rect) }
                            },
                            onOpenFolder = onOpenFolder,
                            onRemoveItem = onRemoveHomeItem,
                            onClockClick = onOpenClockApp,
                            onBatteryWidgetClick = onOpenBatterySettings,
                            onMediaPlayPause = { deviceControlRepository.togglePlayPause() },
                            onMediaNext = { deviceControlRepository.skipNext() },
                            onMediaPrevious = { deviceControlRepository.skipPrevious() },
                            onTapEmptySpace = {
                                if (uiState.isEditMode) onExitEditMode()
                            },
                            onLongPressEmptySpace = {
                                if (!uiState.isEditMode) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onEnterEditMode()
                                }
                            },
                            onItemBoundsChanged = { id, rect -> itemBoundsMap[id] = rect },
                            onSlotBoundsChanged = { slotIdx, rect ->
                                slotBoundsMap[pageIdx to slotIdx] = rect
                            },
                            onLongPressDragStart = { item, center ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (uiState.isEditMode) {
                                    draggingItem = item
                                    dragPointerRoot = center
                                } else {
                                    pendingDragItem = item
                                    pendingDragOrigin = center
                                    pendingDragAccum = Offset.Zero
                                    quickActionTarget = when (item) {
                                        is HomeItem.AppShortcut -> QuickActionTarget.AppTarget(
                                            app = resolveShortcutAsApp(item),
                                            homeItemId = item.id
                                        )
                                        is HomeItem.AppFolder -> QuickActionTarget.FolderTarget(item)
                                    }
                                }
                            },
                            onLongPressDragDelta = { delta ->
                                if (draggingItem != null) {
                                    dragPointerRoot += delta
                                } else if (pendingDragItem != null) {
                                    pendingDragAccum += delta
                                    val dist = hypot(pendingDragAccum.x.toDouble(), pendingDragAccum.y.toDouble())
                                    if (dist > dragStartThresholdPx) {
                                        quickActionTarget = null
                                        if (!uiState.isEditMode) onEnterEditMode()
                                        draggingItem = pendingDragItem
                                        dragPointerRoot = pendingDragOrigin + pendingDragAccum
                                        pendingDragItem = null
                                    }
                                }
                            },
                            onLongPressDragEnd = {
                                if (draggingItem != null) {
                                    finishDrag()
                                }
                                pendingDragItem = null
                            },
                            onLongPressDragCancel = {
                                draggingItem = null
                                pendingDragItem = null
                            }
                        )
                    }
                }
            }

            // Bottom indicator dots + Search pill + Dock (hidden smoothly on App Library page)
            AnimatedVisibility(
                visible = pagerState.currentPage < appLibraryPageIndex,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Page indicator dots + Search pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        FrostedGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tintAlpha = 0.28f,
                            modifier = Modifier
                                .clickable(onClick = onOpenSpotlight)
                                .testTag("home_search_pill")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Open Search",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Search",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (i in 0 until homePages.size) {
                                val selected = pagerState.currentPage == i
                                Box(
                                    modifier = Modifier
                                        .size(if (selected) 8.dp else 6.5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) Color.White else Color.White.copy(alpha = 0.42f)
                                        )
                                        .clickable {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(i)
                                            }
                                        }
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "App Library",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(appLibraryPageIndex)
                                        }
                                    }
                            )
                        }
                    }

                    // Translucent Dock
                    DockBar(
                        dockItems = uiState.dockItems,
                        installedAppsByKey = uiState.installedAppsByKey,
                        customizations = uiState.customizations,
                        badgeCounts = uiState.badgeCounts,
                        settings = uiState.settings,
                        appRepository = appRepository,
                        isEditMode = uiState.isEditMode,
                        draggingItemId = draggingItem?.id,
                        onLaunchApp = { shortcut ->
                            val b = itemBoundsMap[shortcut.id]
                            val androidRect = b?.let {
                                android.graphics.Rect(
                                    it.left.toInt(),
                                    it.top.toInt(),
                                    it.right.toInt(),
                                    it.bottom.toInt()
                                )
                            }
                            triggerZoomLaunch { onLaunchShortcut(shortcut, androidRect) }
                        },
                        onEnterEditMode = onEnterEditMode,
                        onRemoveFromDock = onRemoveHomeItem,
                        onItemBoundsChanged = { id, rect -> itemBoundsMap[id] = rect },
                        onDockBoundsChanged = { dockBounds = it },
                        onStartDrag = { item, rect ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            draggingItem = item
                            dragPointerRoot = rect.center
                        },
                        onQuickAction = { shortcut ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            quickActionTarget = QuickActionTarget.AppTarget(
                                app = resolveShortcutAsApp(shortcut),
                                homeItemId = shortcut.id
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // Expanded Folder Modal
        val activeFolder = uiState.openFolderId?.let { fId ->
            uiState.pages.flatMap { it.items }
                .filterIsInstance<HomeItem.AppFolder>()
                .firstOrNull { it.id == fId }
        }
        FolderExpandedModal(
            folder = activeFolder,
            installedAppsByKey = uiState.installedAppsByKey,
            customizations = uiState.customizations,
            badgeCounts = uiState.badgeCounts,
            settings = uiState.settings,
            appRepository = appRepository,
            isEditMode = uiState.isEditMode,
            onDismiss = { onOpenFolder(null) },
            onRenameFolder = onRenameFolder,
            onLaunchChild = { child ->
                onOpenFolder(null)
                triggerZoomLaunch { onLaunchFolderChild(child) }
            },
            onMoveChildOut = onMoveChildOutOfFolder
        )

        // Spotlight Search Overlay
        SpotlightSearchOverlay(
            visible = uiState.isSpotlightOpen,
            installedApps = uiState.installedApps,
            customizations = uiState.customizations,
            badgeCounts = uiState.badgeCounts,
            settings = uiState.settings,
            appRepository = appRepository,
            onDismiss = onCloseSpotlight,
            onLaunchApp = { app ->
                triggerZoomLaunch { onLaunchApp(app, null) }
            },
            onOpenSettings = onOpenSettings
        )

        // Liquid Glass Control Center Overlay
        ControlCenterOverlay(
            visible = uiState.isControlCenterOpen,
            controlState = uiState.deviceControl,
            onDismiss = onCloseControlCenter,
            onWifiClick = {
                runCatching { context.startActivity(deviceControlRepository.createWifiPanelIntent()) }
            },
            onCellularClick = {
                runCatching { context.startActivity(deviceControlRepository.createInternetPanelIntent()) }
            },
            onBluetoothClick = {
                runCatching { context.startActivity(deviceControlRepository.createBluetoothSettingsIntent()) }
            },
            onAirplaneClick = {
                runCatching { context.startActivity(deviceControlRepository.createAirplaneSettingsIntent()) }
            },
            onToggleFlashlight = { deviceControlRepository.toggleFlashlight() },
            onToggleDnd = {
                deviceControlRepository.toggleDndOrOpenSettings()?.let { intent ->
                    runCatching { context.startActivity(intent) }
                }
            },
            onToggleAutoRotate = {
                deviceControlRepository.toggleAutoRotateOrOpenSettings()?.let { intent ->
                    runCatching { context.startActivity(intent) }
                }
            },
            onOpenTimer = {
                runCatching { context.startActivity(deviceControlRepository.createTimerIntent()) }
            },
            onOpenSettings = onOpenSettings,
            onBrightnessChange = onAdjustBrightness,
            onVolumeChange = { vol -> deviceControlRepository.setMediaVolume(vol) },
            onMediaPlayPause = { deviceControlRepository.togglePlayPause() },
            onMediaNext = { deviceControlRepository.skipNext() },
            onMediaPrevious = { deviceControlRepository.skipPrevious() }
        )

        // Biometric Hidden Apps Vault Modal
        HiddenVaultModal(
            visible = uiState.isHiddenVaultOpen,
            hiddenApps = uiState.hiddenApps,
            customizations = uiState.customizations,
            settings = uiState.settings,
            appRepository = appRepository,
            onDismiss = onCloseHiddenVault,
            onLaunchApp = { app ->
                onCloseHiddenVault()
                triggerZoomLaunch { onLaunchApp(app, null) }
            },
            onUnhideApp = onUnhideApp
        )

        // Haptic Touch Quick Actions Menu
        QuickActionsOverlay(
            target = quickActionTarget,
            settings = uiState.settings,
            customizations = uiState.customizations,
            appRepository = appRepository,
            onDismiss = { quickActionTarget = null },
            onCustomizeApp = { app -> customizingApp = app },
            onHideApp = onHideApp,
            onRemoveFromHome = onRemoveHomeItem,
            onEnterEditMode = onEnterEditMode,
            onOpenAppInfo = { app ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", app.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
            },
            onUninstallApp = { app ->
                val intent = Intent(Intent.ACTION_DELETE).apply {
                    data = Uri.parse("package:${app.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
            },
            onOpenFolder = onOpenFolder
        )

        // Per-App Custom Icon & Name Bottom Sheet
        CustomizeAppSheet(
            app = customizingApp,
            existingCustomization = customizingApp?.let { uiState.customizations[it.uniqueKey] },
            settings = uiState.settings,
            appRepository = appRepository,
            onDismiss = { customizingApp = null },
            onSave = onSaveAppCustomization
        )

        // Floating Drag Overlay Ghost
        val dragged = draggingItem
        if (dragged != null) {
            val iconSizePx = with(density) { uiState.settings.iconSizeDp.dp.toPx() }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragPointerRoot.x - iconSizePx / 2f).roundToInt(),
                            (dragPointerRoot.y - iconSizePx / 2f).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = 1.16f
                        scaleY = 1.16f
                        alpha = 0.94f
                    }
            ) {
                when (dragged) {
                    is HomeItem.AppShortcut -> {
                        val custom = uiState.customizations[dragged.uniqueKey]
                        val displayLabel = custom?.customLabel?.takeIf { it.isNotBlank() } ?: dragged.label
                        val bmp = rememberAppIconBitmap(
                            appRepository = appRepository,
                            uniqueKey = dragged.uniqueKey,
                            packageName = dragged.packageName,
                            activityName = dragged.activityName,
                            label = displayLabel,
                            iconPackMode = uiState.settings.iconPackMode,
                            useIosIconPack = uiState.settings.useIosIconPack,
                            customIconType = custom?.customIconType,
                            customIconValue = custom?.customIconValue
                        )
                        SquircleAppTile(
                            label = displayLabel,
                            iconBitmap = bmp,
                            iconSizeDp = uiState.settings.iconSizeDp.dp,
                            cornerRadiusDp = uiState.settings.iconCornerRadiusDp.dp,
                            iconPackMode = uiState.settings.iconPackMode,
                            showLabel = false,
                            onClick = {},
                            onLongClick = {}
                        )
                    }
                    is HomeItem.AppFolder -> {
                        FolderTile(
                            folder = dragged,
                            iconSizeDp = uiState.settings.iconSizeDp.dp,
                            cornerRadiusDp = uiState.settings.iconCornerRadiusDp.dp,
                            showLabel = false,
                            badgeCounts = emptyMap(),
                            customizations = uiState.customizations,
                            settings = uiState.settings,
                            appRepository = appRepository,
                            isEditMode = false,
                            isDragging = false,
                            isDropTarget = false,
                            onClick = {},
                            onLongClick = {},
                            onRemoveFolder = {}
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeGridPage(
    page: HomePage,
    uiState: LauncherUiState,
    appRepository: AppRepository,
    draggingItemId: String?,
    hoveredFolderTargetId: String?,
    onLaunchShortcut: (HomeItem.AppShortcut, android.graphics.Rect?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClockClick: () -> Unit,
    onBatteryWidgetClick: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onTapEmptySpace: () -> Unit,
    onLongPressEmptySpace: () -> Unit,
    onItemBoundsChanged: (String, Rect) -> Unit,
    onSlotBoundsChanged: (Int, Rect) -> Unit,
    onLongPressDragStart: (HomeItem, Offset) -> Unit,
    onLongPressDragDelta: (Offset) -> Unit,
    onLongPressDragEnd: () -> Unit,
    onLongPressDragCancel: () -> Unit
) {
    val preset = uiState.settings.gridPreset
    val columns = preset.columns
    val appRows = if (page.pageIndex == 0) (preset.rows - 2).coerceAtLeast(2) else preset.rows
    val capacity = LayoutRepository.pageCapacity(page.pageIndex, preset)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(uiState.isEditMode) {
                detectTapGestures(
                    onTap = { onTapEmptySpace() },
                    onLongPress = { onLongPressEmptySpace() }
                )
            }
            .padding(horizontal = 16.dp)
    ) {
        val rowHeight = if (page.pageIndex == 0) {
            (maxHeight - 152.dp) / appRows
        } else {
            maxHeight / appRows
        }.coerceAtLeast(78.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top
        ) {
            if (page.pageIndex == 0) {
                Spacer(modifier = Modifier.height(4.dp))
                HomeTopWidgetSection(
                    widgetStyle = uiState.settings.widgetStyle,
                    battery = uiState.deviceControl.battery,
                    media = uiState.deviceControl.media,
                    availableStorageGb = uiState.deviceControl.availableStorageGb,
                    onClockClick = onClockClick,
                    onBatteryWidgetClick = onBatteryWidgetClick,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrevious = onMediaPrevious,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            for (row in 0 until appRows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0 until columns) {
                        val slotIdx = row * columns + col
                        val item = page.items.getOrNull(slotIdx)

                        var cellCenter by remember { mutableStateOf(Offset.Zero) }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .onGloballyPositioned { coords ->
                                    val b = coords.boundsInRoot()
                                    cellCenter = b.center
                                    if (slotIdx < capacity) {
                                        onSlotBoundsChanged(slotIdx, b)
                                    }
                                    if (item != null) {
                                        onItemBoundsChanged(item.id, b)
                                    }
                                }
                                .then(
                                    if (item != null) {
                                        Modifier.pointerInput(item.id, uiState.isEditMode) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { _ ->
                                                    onLongPressDragStart(item, cellCenter)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    onLongPressDragDelta(dragAmount)
                                                },
                                                onDragEnd = onLongPressDragEnd,
                                                onDragCancel = onLongPressDragCancel
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when (item) {
                                is HomeItem.AppShortcut -> {
                                    val app = uiState.installedAppsByKey[item.uniqueKey]
                                    val custom = uiState.customizations[item.uniqueKey]
                                    val displayLabel = custom?.customLabel?.takeIf { it.isNotBlank() } ?: item.label
                                    val bmp = rememberAppIconBitmap(
                                        appRepository = appRepository,
                                        uniqueKey = item.uniqueKey,
                                        packageName = item.packageName,
                                        activityName = item.activityName,
                                        label = displayLabel,
                                        iconPackMode = uiState.settings.iconPackMode,
                                        useIosIconPack = uiState.settings.useIosIconPack,
                                        customIconType = custom?.customIconType,
                                        customIconValue = custom?.customIconValue
                                    )
                                    val badge = uiState.badgeCounts[item.packageName] ?: 0
                                    val isDropTarget = hoveredFolderTargetId == item.id

                                    Box(
                                        modifier = Modifier.graphicsLayer {
                                            if (isDropTarget) {
                                                scaleX = 1.14f
                                                scaleY = 1.14f
                                            }
                                        }
                                    ) {
                                        SquircleAppTile(
                                            label = displayLabel,
                                            iconBitmap = bmp,
                                            iconSizeDp = uiState.settings.iconSizeDp.dp,
                                            cornerRadiusDp = uiState.settings.iconCornerRadiusDp.dp,
                                            iconPackMode = uiState.settings.iconPackMode,
                                            showLabel = uiState.settings.showLabels,
                                            badgeCount = badge,
                                            isWorkProfile = app?.isWorkProfile == true,
                                            isClonedProfile = app?.isClonedProfile == true,
                                            isEditMode = uiState.isEditMode,
                                            jiggleAnimationEnabled = uiState.settings.jiggleEnabled,
                                            seedKey = item.id,
                                            isDragging = draggingItemId == item.id,
                                            testTag = "home_app_${item.packageName}",
                                            onClick = {
                                                if (!uiState.isEditMode) {
                                                    onLaunchShortcut(item, null)
                                                }
                                            },
                                            onLongClick = {},
                                            onRemoveClick = { onRemoveItem(item.id) }
                                        )
                                    }
                                }

                                is HomeItem.AppFolder -> {
                                    FolderTile(
                                        folder = item,
                                        iconSizeDp = uiState.settings.iconSizeDp.dp,
                                        cornerRadiusDp = uiState.settings.iconCornerRadiusDp.dp,
                                        showLabel = uiState.settings.showLabels,
                                        badgeCounts = uiState.badgeCounts,
                                        customizations = uiState.customizations,
                                        settings = uiState.settings,
                                        appRepository = appRepository,
                                        isEditMode = uiState.isEditMode,
                                        isDragging = draggingItemId == item.id,
                                        isDropTarget = hoveredFolderTargetId == item.id,
                                        onClick = {
                                            onOpenFolder(item.id)
                                        },
                                        onLongClick = {},
                                        onRemoveFolder = { onRemoveItem(item.id) }
                                    )
                                }

                                null -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
