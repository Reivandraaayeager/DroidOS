package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppRepository
import com.example.domain.model.AppCustomization
import com.example.domain.model.InstalledApp
import com.example.domain.model.LauncherSettings
import com.example.domain.util.FuzzyMatcher

@Composable
fun SpotlightSearchOverlay(
    visible: Boolean,
    installedApps: List<InstalledApp>,
    customizations: Map<String, AppCustomization> = emptyMap(),
    badgeCounts: Map<String, Int>,
    settings: LauncherSettings,
    appRepository: AppRepository,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 8 },
        exit = fadeOut() + slideOutVertically { -it / 8 }
    ) {
        var query by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(visible) {
            if (visible) {
                query = ""
                focusRequester.requestFocus()
            }
        }

        val results = remember(query, installedApps) {
            if (query.isBlank()) {
                installedApps.take(8)
            } else {
                FuzzyMatcher.searchApps(query, installedApps)
            }
        }

        FrostedGlassSurface(
            shape = RoundedCornerShape(0.dp),
            tintAlpha = 0.56f,
            drawFullScreenBlurredBackdrop = true,
            modifier = Modifier
                .fillMaxSize()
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
                    .imePadding()
                    .padding(horizontal = 18.dp)
            ) {
                Spacer(modifier = Modifier.height(14.dp))

                // Spotlight search bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tintAlpha = 0.36f,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search apps",
                                        color = Color.White.copy(alpha = 0.7f),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                                    cursorBrush = SolidColor(Color.White),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            results.firstOrNull()?.let { top ->
                                                onDismiss()
                                                onLaunchApp(top)
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .testTag("spotlight_search_input")
                                )
                            }
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.testTag("spotlight_clear_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .testTag("spotlight_cancel_btn")
                    ) {
                        Text(
                            text = "Cancel",
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = if (query.isBlank()) "SUGGESTIONS" else "APPLICATIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    letterSpacing = 0.9.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (query.isBlank()) {
                    // Two-row suggestion grid
                    val topRow = results.take(4)
                    val secondRow = results.drop(4).take(4)
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        tintAlpha = 0.28f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp, horizontal = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            listOf(topRow, secondRow).filter { it.isNotEmpty() }.forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    rowApps.forEach { app ->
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
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            SquircleAppTile(
                                                label = app.label,
                                                iconBitmap = bmp,
                                                iconSizeDp = 54.dp,
                                                cornerRadiusDp = settings.iconCornerRadiusDp.dp,
                                                iconPackMode = settings.iconPackMode,
                                                showLabel = true,
                                                badgeCount = badgeCounts[app.packageName] ?: 0,
                                                isWorkProfile = app.isWorkProfile,
                                                isClonedProfile = app.isClonedProfile,
                                                onClick = {
                                                    onDismiss()
                                                    onLaunchApp(app)
                                                },
                                                onLongClick = {}
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val qLower = query.trim().lowercase()
                    val matchesLauncherSettings = listOf(
                        "aero", "launcher", "setting", "default", "off", "exit", "keluar", "matikan"
                    ).any { qLower.contains(it) || it.startsWith(qLower) }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (matchesLauncherSettings) {
                            item(key = "__aero_settings__") {
                                FrostedGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    tintAlpha = 0.34f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onDismiss()
                                            onOpenSettings()
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(SquircleShape(12.dp))
                                                .background(Color(0xFF0A84FF).copy(alpha = 0.8f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Settings,
                                                contentDescription = "Aero Home Settings",
                                                tint = Color.White
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Aero Home Settings",
                                                color = Color.White,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "Icons, Grid, or Turn Off Default Launcher",
                                                color = Color.White.copy(alpha = 0.78f),
                                                fontSize = 12.sp
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.65f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (results.isEmpty() && !matchesLauncherSettings) {
                            item(key = "__empty__") {
                                FrostedGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    tintAlpha = 0.26f,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No installed apps matched \"$query\"",
                                        color = Color.White.copy(alpha = 0.8f),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else {
                            items(results, key = { it.uniqueKey }) { app ->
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
                                FrostedGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    tintAlpha = 0.28f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onDismiss()
                                            onLaunchApp(app)
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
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
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "Open ${app.label}",
                                            tint = Color.White.copy(alpha = 0.65f),
                                            modifier = Modifier.size(18.dp)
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
