package com.example

import android.app.WallpaperManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.domain.model.ThemeMode
import com.example.domain.model.WallpaperMode
import com.example.ui.components.LocalWallpaperBackdrop
import com.example.ui.components.WallpaperBackdropState
import com.example.ui.screens.LauncherHomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AeroHomeTheme
import com.example.ui.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private val defaultLauncherResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val homePageRequest by viewModel.homePageRequest.collectAsStateWithLifecycle()

            val isDark = when (uiState.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Apply Android 12+ window background blur radius when Spotlight or Folder modal is open
            LaunchedEffect(uiState.isSpotlightOpen, uiState.openFolderId) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val shouldBlurWindow = uiState.isSpotlightOpen || uiState.openFolderId != null
                    runCatching {
                        window.setBackgroundBlurRadius(if (shouldBlurWindow) 48 else 0)
                    }
                }
            }

            AeroHomeTheme(themeMode = uiState.settings.themeMode) {
                val backdropState = rememberWallpaperBackdropState(
                    wallpaperMode = uiState.settings.wallpaperMode,
                    customWallpaperUri = uiState.settings.customWallpaperUri,
                    isDarkTheme = isDark
                )

                CompositionLocalProvider(LocalWallpaperBackdrop provides backdropState) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Wallpaper layer:
                        // - SYSTEM mode leaves window transparent so live system wallpaper shows via windowShowWallpaper=true
                        //   (and if WallpaperManager returned a snapshot bitmap we also supply it for RenderEffect blur!)
                        // - AERO_ART / CUSTOM_PHOTO draws in-app wallpaper directly with RenderEffect blur support.
                        when (uiState.settings.wallpaperMode) {
                            WallpaperMode.SYSTEM -> {
                                // Live system wallpaper shows through transparent window!
                            }
                            WallpaperMode.AERO_ART -> {
                                backdropState.painter?.let { p ->
                                    Image(
                                        painter = p,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            WallpaperMode.CUSTOM_PHOTO -> {
                                backdropState.painter?.let { p ->
                                    Image(
                                        painter = p,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        if (!uiState.settings.hasCompletedOnboarding) {
                            OnboardingScreen(
                                isDefaultLauncher = uiState.isDefaultLauncher,
                                isNotificationAccessGranted = uiState.isNotificationAccessGranted,
                                onRequestDefaultLauncher = { launchDefaultHomePrompt() },
                                onRequestNotificationAccess = {
                                    runCatching {
                                        startActivity(viewModel.createNotificationAccessIntent())
                                    }
                                },
                                onContinue = { viewModel.completeOnboarding() }
                            )
                        } else if (uiState.isSettingsOpen) {
                            BackHandler {
                                viewModel.setSettingsOpen(false)
                            }
                            SettingsScreen(
                                uiState = uiState,
                                onBack = { viewModel.setSettingsOpen(false) },
                                onUpdateCornerRadius = viewModel::updateIconCornerRadius,
                                onUpdateIconSize = viewModel::updateIconSize,
                                onUpdateGridPreset = viewModel::updateGridPreset,
                                onUpdateShowLabels = viewModel::updateShowLabels,
                                onUpdateJiggleEnabled = viewModel::updateJiggleEnabled,
                                onUpdateIconPackMode = viewModel::updateIconPackMode,
                                onUpdateUseIosIconPack = viewModel::updateUseIosIconPack,
                                onUpdateThemeMode = viewModel::updateThemeMode,
                                onUpdateWallpaperMode = viewModel::updateWallpaperMode,
                                onRequestDefaultLauncher = { launchDefaultHomePrompt() },
                                onSwitchDefaultLauncher = { switchDefaultHomeSettings() },
                                onExitToPhoneHome = { exitToSystemPhoneHome() },
                                onRequestNotificationAccess = {
                                    runCatching {
                                        startActivity(viewModel.createNotificationAccessIntent())
                                    }
                                },
                                onResetLayout = viewModel::resetHomeLayout
                            )
                        } else {
                            // Proper launcher BackHandler: close overlays/edit mode or return to Page 0, never exit home
                            BackHandler {
                                when {
                                    uiState.isSpotlightOpen -> viewModel.setSpotlightOpen(false)
                                    uiState.openFolderId != null -> viewModel.openFolder(null)
                                    uiState.isEditMode -> viewModel.setEditMode(false)
                                    else -> viewModel.handleHomeIntent()
                                }
                            }

                            LauncherHomeScreen(
                                uiState = uiState,
                                appRepository = viewModel.appRepository,
                                homePageRequest = homePageRequest,
                                onLaunchShortcut = { shortcut, bounds ->
                                    viewModel.launchShortcut(shortcut, bounds)
                                },
                                onLaunchApp = { app, bounds ->
                                    viewModel.launchApp(app, bounds)
                                },
                                onEnterEditMode = { viewModel.setEditMode(true) },
                                onExitEditMode = { viewModel.setEditMode(false) },
                                onRemoveHomeItem = viewModel::removeHomeItem,
                                onMoveItemToPageSlot = viewModel::moveItemToPageSlot,
                                onMoveItemToDock = viewModel::moveItemToDock,
                                onCombineIntoFolder = viewModel::combineIntoFolder,
                                onOpenFolder = viewModel::openFolder,
                                onRenameFolder = viewModel::renameFolder,
                                onLaunchFolderChild = { child ->
                                    viewModel.launchFolderChild(child, null)
                                },
                                onMoveChildOutOfFolder = viewModel::moveChildOutOfFolder,
                                onAddAppToHome = viewModel::addAppToHome,
                                onDuplicateAppToHome = viewModel::duplicateShortcutToHome,
                                onOpenSpotlight = { viewModel.setSpotlightOpen(true) },
                                onCloseSpotlight = { viewModel.setSpotlightOpen(false) },
                                onOpenSettings = { viewModel.setSettingsOpen(true) }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemPermissions()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN &&
            intent.hasCategory(Intent.CATEGORY_HOME)
        ) {
            viewModel.handleHomeIntent()
        }
    }

    private fun launchDefaultHomePrompt() {
        runCatching {
            defaultLauncherResultLauncher.launch(viewModel.createDefaultLauncherRequestIntent())
        }
    }

    private fun switchDefaultHomeSettings() {
        runCatching {
            defaultLauncherResultLauncher.launch(viewModel.createSwitchDefaultLauncherIntent())
        }.onFailure {
            runCatching {
                startActivity(Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            }
        }
    }

    private fun exitToSystemPhoneHome() {
        viewModel.setSettingsOpen(false)
        val otherLauncherIntent = viewModel.createOtherLauncherHomeIntent()
        if (otherLauncherIntent != null) {
            runCatching { startActivity(otherLauncherIntent) }
        }
        moveTaskToBack(true)
    }
}

@Composable
private fun rememberWallpaperBackdropState(
    wallpaperMode: WallpaperMode,
    customWallpaperUri: String?,
    isDarkTheme: Boolean
): WallpaperBackdropState {
    val context = LocalContext.current
    val aeroArtPainter = painterResource(id = R.drawable.img_default_wallpaper)
    val customPainter = if (wallpaperMode == WallpaperMode.CUSTOM_PHOTO && !customWallpaperUri.isNullOrBlank()) {
        rememberAsyncImagePainter(model = customWallpaperUri)
    } else {
        null
    }

    val systemBitmap: ImageBitmap? = remember(wallpaperMode) {
        if (wallpaperMode == WallpaperMode.SYSTEM) {
            try {
                val wm = WallpaperManager.getInstance(context)
                wm.peekFastDrawable()?.toBitmap(width = 360, height = 720)?.asImageBitmap()
            } catch (_: SecurityException) {
                null
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    return when (wallpaperMode) {
        WallpaperMode.SYSTEM -> WallpaperBackdropState(
            painter = null,
            bitmap = systemBitmap,
            isDarkTheme = isDarkTheme
        )
        WallpaperMode.AERO_ART -> WallpaperBackdropState(
            painter = aeroArtPainter,
            bitmap = null,
            isDarkTheme = isDarkTheme
        )
        WallpaperMode.CUSTOM_PHOTO -> WallpaperBackdropState(
            painter = customPainter ?: aeroArtPainter,
            bitmap = null,
            isDarkTheme = isDarkTheme
        )
    }
}
