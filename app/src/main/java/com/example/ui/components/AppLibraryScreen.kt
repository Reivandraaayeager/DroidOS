package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppRepository
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import com.example.domain.model.AppCustomization
import com.example.domain.model.AppCategory
import com.example.domain.model.InstalledApp
import com.example.domain.model.LauncherSettings
import com.example.domain.util.FuzzyMatcher

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLibraryScreen(
    installedApps: List<InstalledApp>,
    customizations: Map<String, AppCustomization> = emptyMap(),
    hiddenAppCount: Int = 0,
    badgeCounts: Map<String, Int>,
    settings: LauncherSettings,
    appRepository: AppRepository,
    onLaunchApp: (InstalledApp) -> Unit,
    onAddToHome: (InstalledApp) -> Unit,
    onDuplicateToHome: (InstalledApp) -> Unit = onAddToHome,
    onCustomizeApp: (InstalledApp) -> Unit = {},
    onHideApp: (InstalledApp) -> Unit = {},
    onOpenHiddenVault: () -> Unit = {},
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var expandedCategory by remember { mutableStateOf<Pair<AppCategory, List<InstalledApp>>?>(null) }
    var actionSheetApp by remember { mutableStateOf<InstalledApp?>(null) }
    val context = LocalContext.current

    val groupedCategories = remember(installedApps) {
        AppCategory.entries.mapNotNull { cat ->
            val list = installedApps.filter { it.category == cat }
            if (list.isNotEmpty()) cat to list else null
        }
    }

    val filteredApps = remember(query, installedApps) {
        if (query.isBlank()) emptyList() else FuzzyMatcher.searchApps(query, installedApps)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top search bar + settings icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FrostedGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    tintAlpha = 0.34f,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search App Library",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "App Library",
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                                cursorBrush = SolidColor(Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_library_search_input")
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.testTag("app_library_clear_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FrostedGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    tintAlpha = 0.34f
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("app_library_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Launcher Settings",
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (query.isNotBlank()) {
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No apps matching \"$query\"",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        items(filteredApps, key = { it.uniqueKey }) { app ->
                            AppLibraryListRow(
                                app = app,
                                customization = customizations[app.uniqueKey],
                                badgeCount = badgeCounts[app.packageName] ?: 0,
                                settings = settings,
                                appRepository = appRepository,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { actionSheetApp = app }
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(groupedCategories, key = { it.first.name }) { (category, apps) ->
                        CategoryClusterCard(
                            category = category,
                            apps = apps,
                            customizations = customizations,
                            badgeCounts = badgeCounts,
                            settings = settings,
                            appRepository = appRepository,
                            onLaunchApp = onLaunchApp,
                            onLongPressApp = { actionSheetApp = it },
                            onExpandCategory = { expandedCategory = category to apps }
                        )
                    }

                    // Biometric Hidden Apps Folder Card at bottom of App Library
                    item(key = "__hidden_vault__", span = { GridItemSpan(2) }) {
                        FrostedGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            tintAlpha = 0.28f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenHiddenVault)
                                .testTag("app_library_hidden_vault_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(SquircleShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Hidden Apps",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Hidden",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (hiddenAppCount == 0) {
                                                "Tap to open Biometric Vault"
                                            } else {
                                                "$hiddenAppCount locked apps • Tap to unlock"
                                            },
                                            color = Color.White.copy(alpha = 0.74f),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expanded Category Overlay
        AnimatedVisibility(
            visible = expandedCategory != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f)
        ) {
            expandedCategory?.let { (cat, apps) ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { expandedCategory = null }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = cat.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FrostedGlassSurface(
                            shape = RoundedCornerShape(32.dp),
                            tintAlpha = 0.40f,
                            drawFullScreenBlurredBackdrop = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp)
                            ) {
                                items(apps, key = { it.uniqueKey }) { app ->
                                    val custom = customizations[app.uniqueKey]
                                    val bmp = rememberAppIconBitmap(
                                        appRepository = appRepository,
                                        uniqueKey = app.uniqueKey,
                                        packageName = app.packageName,
                                        activityName = app.activityName,
                                        label = app.label,
                                        iconPackMode = settings.iconPackMode,
                                        useIosIconPack = settings.useIosIconPack,
                                        customIconType = custom?.customIconType,
                                        customIconValue = custom?.customIconValue
                                    )
                                    SquircleAppTile(
                                        label = app.label,
                                        iconBitmap = bmp,
                                        iconSizeDp = 52.dp,
                                        cornerRadiusDp = settings.iconCornerRadiusDp.dp,
                                        iconPackMode = settings.iconPackMode,
                                        showLabel = true,
                                        badgeCount = badgeCounts[app.packageName] ?: 0,
                                        isWorkProfile = app.isWorkProfile,
                                        isClonedProfile = app.isClonedProfile,
                                        onClick = {
                                            expandedCategory = null
                                            onLaunchApp(app)
                                        },
                                        onLongClick = { actionSheetApp = app }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Long-press app actions sheet
        actionSheetApp?.let { targetApp ->
            ModalBottomSheet(
                onDismissRequest = { actionSheetApp = null }
            ) {
                Column(modifier = Modifier.padding(bottom = 24.dp)) {
                    Text(
                        text = buildString {
                            append(targetApp.label)
                            if (targetApp.isClonedProfile) append(" (Cloned)")
                            else if (targetApp.isWorkProfile) append(" (Work)")
                        },
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    ListItem(
                        headlineContent = { Text("Customize Icon & Name") },
                        leadingContent = {
                            Icon(Icons.Rounded.Palette, contentDescription = null)
                        },
                        modifier = Modifier.clickable {
                            actionSheetApp = null
                            onCustomizeApp(targetApp)
                        }
                    )
                    ListItem(
                        headlineContent = { Text("Hide & Lock App") },
                        leadingContent = {
                            Icon(Icons.Rounded.Lock, contentDescription = null)
                        },
                        modifier = Modifier.clickable {
                            actionSheetApp = null
                            onHideApp(targetApp)
                        }
                    )
                    ListItem(
                        headlineContent = { Text("Add to Home Screen") },
                        leadingContent = {
                            Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null)
                        },
                        modifier = Modifier.clickable {
                            onAddToHome(targetApp)
                            actionSheetApp = null
                        }
                    )
                    ListItem(
                        headlineContent = { Text("Pin Extra Shortcut (Clone)") },
                        leadingContent = {
                            Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null)
                        },
                        modifier = Modifier.clickable {
                            onDuplicateToHome(targetApp)
                            actionSheetApp = null
                        }
                    )
                    ListItem(
                        headlineContent = { Text("App Info") },
                        leadingContent = {
                            Icon(Icons.Rounded.Info, contentDescription = null)
                        },
                        modifier = Modifier.clickable {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", targetApp.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                            actionSheetApp = null
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryClusterCard(
    category: AppCategory,
    apps: List<InstalledApp>,
    customizations: Map<String, AppCustomization>,
    badgeCounts: Map<String, Int>,
    settings: LauncherSettings,
    appRepository: AppRepository,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onExpandCategory: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FrostedGlassSurface(
            shape = RoundedCornerShape(26.dp),
            tintAlpha = 0.28f,
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp)
                .clickable(onClick = onExpandCategory)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val topRow = apps.take(2)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (i in 0..1) {
                        val app = topRow.getOrNull(i)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (app != null) {
                                ClusterAppIcon(
                                    app = app,
                                    customization = customizations[app.uniqueKey],
                                    badgeCount = badgeCounts[app.packageName] ?: 0,
                                    settings = settings,
                                    appRepository = appRepository,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val third = apps.getOrNull(2)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (third != null) {
                            ClusterAppIcon(
                                app = third,
                                customization = customizations[third.uniqueKey],
                                badgeCount = badgeCounts[third.packageName] ?: 0,
                                settings = settings,
                                appRepository = appRepository,
                                onClick = { onLaunchApp(third) },
                                onLongClick = { onLongPressApp(third) }
                            )
                        }
                    }

                    // 4th slot: either single 4th app OR mini 2x2 cluster if > 4 apps
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (apps.size == 4) {
                            val fourth = apps[3]
                            ClusterAppIcon(
                                app = fourth,
                                customization = customizations[fourth.uniqueKey],
                                badgeCount = badgeCounts[fourth.packageName] ?: 0,
                                settings = settings,
                                appRepository = appRepository,
                                onClick = { onLaunchApp(fourth) },
                                onLongClick = { onLongPressApp(fourth) }
                            )
                        } else if (apps.size > 4) {
                            val miniApps = apps.drop(3).take(4)
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(SquircleShape(settings.iconCornerRadiusDp.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable(onClick = onExpandCategory)
                                    .padding(5.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    for (r in 0..1) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            for (c in 0..1) {
                                                val mini = miniApps.getOrNull(r * 2 + c)
                                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                                    if (mini != null) {
                                                        val custom = customizations[mini.uniqueKey]
                                                        val bmp = rememberAppIconBitmap(
                                                            appRepository = appRepository,
                                                            uniqueKey = mini.uniqueKey,
                                                            packageName = mini.packageName,
                                                            activityName = mini.activityName,
                                                            label = mini.label,
                                                            iconPackMode = settings.iconPackMode,
                                                            useIosIconPack = settings.useIosIconPack,
                                                            customIconType = custom?.customIconType,
                                                            customIconValue = custom?.customIconValue
                                                        )
                                                        if (bmp != null) {
                                                            Image(
                                                                bitmap = bmp,
                                                                contentDescription = null,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .clip(SquircleShape(6.dp))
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
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = category.displayName,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClusterAppIcon(
    app: InstalledApp,
    customization: AppCustomization?,
    badgeCount: Int,
    settings: LauncherSettings,
    appRepository: AppRepository,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bmp = rememberAppIconBitmap(
        appRepository = appRepository,
        uniqueKey = app.uniqueKey,
        packageName = app.packageName,
        activityName = app.activityName,
        label = app.label,
        iconPackMode = settings.iconPackMode,
        useIosIconPack = settings.useIosIconPack,
        customIconType = customization?.customIconType,
        customIconValue = customization?.customIconValue
    )
    SquircleAppTile(
        label = app.label,
        iconBitmap = bmp,
        iconSizeDp = 54.dp,
        cornerRadiusDp = settings.iconCornerRadiusDp.dp,
        iconPackMode = settings.iconPackMode,
        showLabel = false,
        badgeCount = badgeCount,
        isWorkProfile = app.isWorkProfile,
        isClonedProfile = app.isClonedProfile,
        onClick = onClick,
        onLongClick = onLongClick
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppLibraryListRow(
    app: InstalledApp,
    customization: AppCustomization?,
    badgeCount: Int,
    settings: LauncherSettings,
    appRepository: AppRepository,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bmp = rememberAppIconBitmap(
        appRepository = appRepository,
        uniqueKey = app.uniqueKey,
        packageName = app.packageName,
        activityName = app.activityName,
        label = app.label,
        iconPackMode = settings.iconPackMode,
        useIosIconPack = settings.useIosIconPack,
        customIconType = customization?.customIconType,
        customIconValue = customization?.customIconValue
    )

    FrostedGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tintAlpha = 0.24f,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(SquircleShape(12.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = app.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        app.isClonedProfile -> "${app.category.displayName} • Cloned"
                        app.isWorkProfile -> "${app.category.displayName} • Work"
                        else -> app.category.displayName
                    },
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFF3B30))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
