package com.example.ui.viewmodel

import android.app.Application
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ContainerType
import com.example.data.local.LauncherDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AppRepository
import com.example.data.repository.LayoutRepository
import com.example.data.repository.NotificationBadgeRepository
import com.example.domain.model.FolderAppItem
import com.example.domain.model.GridPreset
import com.example.domain.model.HomeItem
import com.example.domain.model.HomePage
import com.example.domain.model.IconPackMode
import com.example.domain.model.InstalledApp
import com.example.domain.model.LauncherSettings
import com.example.domain.model.ThemeMode
import com.example.domain.model.WallpaperMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LauncherUiState(
    val isLoading: Boolean = true,
    val installedApps: List<InstalledApp> = emptyList(),
    val installedAppsByKey: Map<String, InstalledApp> = emptyMap(),
    val pages: List<HomePage> = listOf(HomePage(0, emptyList())),
    val dockItems: List<HomeItem.AppShortcut> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
    val badgeCounts: Map<String, Int> = emptyMap(),
    val isDefaultLauncher: Boolean = false,
    val isNotificationAccessGranted: Boolean = false,
    val isEditMode: Boolean = false,
    val isSpotlightOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val openFolderId: String? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LauncherDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    val appRepository = AppRepository(application)
    private val layoutRepository = LayoutRepository(database.launcherDao())

    private val knownPackageKeys = mutableSetOf<String>()
    private var initialSyncCompleted = false

    private val _isEditMode = MutableStateFlow(false)
    private val _isSpotlightOpen = MutableStateFlow(false)
    private val _isSettingsOpen = MutableStateFlow(false)
    private val _openFolderId = MutableStateFlow<String?>(null)
    private val _isDefaultLauncher = MutableStateFlow(checkIsDefaultLauncher(application))
    private val _isNotificationGranted = MutableStateFlow(
        NotificationBadgeRepository.isPermissionGranted(application)
    )
    private val _isLoading = MutableStateFlow(true)

    private val _homePageRequest = MutableStateFlow(0)
    val homePageRequest: StateFlow<Int> = _homePageRequest.asStateFlow()

    val settingsFlow: StateFlow<LauncherSettings> = settingsStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LauncherSettings()
        )

    private val layoutFlow = layoutRepository.observeLayout(
        settingsFlow.map { it.gridPreset }.distinctUntilChanged()
    )

    val uiState: StateFlow<LauncherUiState> = combine(
        _isLoading,
        appRepository.installedApps,
        layoutFlow,
        settingsFlow,
        NotificationBadgeRepository.badgeCounts,
        _isDefaultLauncher,
        _isNotificationGranted,
        _isEditMode,
        _isSpotlightOpen,
        _isSettingsOpen,
        _openFolderId
    ) { values ->
        val loading = values[0] as Boolean
        @Suppress("UNCHECKED_CAST")
        val apps = values[1] as List<InstalledApp>
        val layout = values[2] as com.example.data.repository.PersistedLayout
        val settings = values[3] as LauncherSettings
        @Suppress("UNCHECKED_CAST")
        val badges = values[4] as Map<String, Int>
        val isDefault = values[5] as Boolean
        val isNotifGranted = values[6] as Boolean
        val editMode = values[7] as Boolean
        val spotlight = values[8] as Boolean
        val settingsOpen = values[9] as Boolean
        val folderId = values[10] as String?

        LauncherUiState(
            isLoading = loading,
            installedApps = apps,
            installedAppsByKey = apps.associateBy { it.uniqueKey },
            pages = layout.pages.ifEmpty { listOf(HomePage(0, emptyList())) },
            dockItems = layout.dockItems,
            settings = settings,
            badgeCounts = badges,
            isDefaultLauncher = isDefault,
            isNotificationAccessGranted = isNotifGranted,
            isEditMode = editMode,
            isSpotlightOpen = spotlight,
            isSettingsOpen = settingsOpen,
            openFolderId = folderId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LauncherUiState()
    )

    init {
        appRepository.registerListeners {
            refreshInstalledApps()
        }
        refreshInstalledApps()
    }

    override fun onCleared() {
        super.onCleared()
        appRepository.unregisterListeners()
    }

    fun refreshSystemPermissions() {
        val ctx = getApplication<Application>()
        _isDefaultLauncher.value = checkIsDefaultLauncher(ctx)
        _isNotificationGranted.value = NotificationBadgeRepository.isPermissionGranted(ctx)
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = appRepository.loadInstalledApps()
            val activeSerials = appRepository.activeProfileSerials
            val currentPreset = settingsStore.settingsFlow.first().gridPreset

            if (!initialSyncCompleted) {
                initialSyncCompleted = true
                knownPackageKeys.addAll(apps.map { it.uniqueKey })
                layoutRepository.syncWithInstalledApps(apps, currentPreset, activeSerials)
            } else {
                val newlyInstalled = apps.filter { it.uniqueKey !in knownPackageKeys }
                knownPackageKeys.clear()
                knownPackageKeys.addAll(apps.map { it.uniqueKey })
                layoutRepository.syncWithInstalledApps(apps, currentPreset, activeSerials)
                if (newlyInstalled.isNotEmpty()) {
                    layoutRepository.addNewlyInstalledApps(newlyInstalled, currentPreset)
                }
            }
            _isLoading.value = false
        }
    }

    fun handleHomeIntent() {
        _isSpotlightOpen.value = false
        _isSettingsOpen.value = false
        _openFolderId.value = null
        _isEditMode.value = false
        _homePageRequest.value += 1
    }

    fun setEditMode(enabled: Boolean) {
        _isEditMode.value = enabled
    }

    fun setSpotlightOpen(open: Boolean) {
        _isSpotlightOpen.value = open
        if (open) _openFolderId.value = null
    }

    fun setSettingsOpen(open: Boolean) {
        _isSettingsOpen.value = open
        if (open) {
            _isEditMode.value = false
            _isSpotlightOpen.value = false
            _openFolderId.value = null
        }
    }

    fun openFolder(folderId: String?) {
        _openFolderId.value = folderId
    }

    fun launchShortcut(shortcut: HomeItem.AppShortcut, bounds: Rect? = null): Boolean {
        val app = uiState.value.installedAppsByKey[shortcut.uniqueKey]
            ?: InstalledApp(
                packageName = shortcut.packageName,
                activityName = shortcut.activityName,
                label = shortcut.label,
                category = com.example.domain.model.AppCategory.OTHER,
                userSerialNumber = shortcut.userSerialNumber
            )
        return appRepository.launchApp(app, bounds)
    }

    fun launchFolderChild(child: FolderAppItem, bounds: Rect? = null): Boolean {
        val app = uiState.value.installedAppsByKey[child.uniqueKey]
            ?: InstalledApp(
                packageName = child.packageName,
                activityName = child.activityName,
                label = child.label,
                category = com.example.domain.model.AppCategory.OTHER,
                userSerialNumber = child.userSerialNumber
            )
        return appRepository.launchApp(app, bounds)
    }

    fun launchApp(app: InstalledApp, bounds: Rect? = null): Boolean {
        return appRepository.launchApp(app, bounds)
    }

    fun removeHomeItem(itemId: String) {
        viewModelScope.launch {
            layoutRepository.removeHomeItem(itemId)
        }
    }

    fun moveItemToPageSlot(itemId: String, targetPage: Int, targetSlot: Int) {
        viewModelScope.launch {
            layoutRepository.moveItemToPosition(
                itemId = itemId,
                targetContainer = ContainerType.PAGE,
                targetPageIndex = targetPage,
                targetPositionIndex = targetSlot,
                gridPreset = uiState.value.settings.gridPreset
            )
        }
    }

    fun moveItemToDock(itemId: String, dockSlot: Int) {
        viewModelScope.launch {
            layoutRepository.moveItemToPosition(
                itemId = itemId,
                targetContainer = ContainerType.DOCK,
                targetPageIndex = 0,
                targetPositionIndex = dockSlot,
                gridPreset = uiState.value.settings.gridPreset
            )
        }
    }

    fun combineIntoFolder(draggedId: String, targetId: String) {
        viewModelScope.launch {
            layoutRepository.combineIntoFolder(
                draggedItemId = draggedId,
                targetItemId = targetId,
                installedAppsByKey = uiState.value.installedAppsByKey
            )
        }
    }

    fun renameFolder(folderId: String, newTitle: String) {
        viewModelScope.launch {
            layoutRepository.renameFolder(folderId, newTitle)
        }
    }

    fun moveChildOutOfFolder(folderId: String, childId: String) {
        viewModelScope.launch {
            layoutRepository.moveChildOutOfFolder(
                folderId = folderId,
                childId = childId,
                gridPreset = uiState.value.settings.gridPreset
            )
        }
    }

    fun addAppToHome(app: InstalledApp) {
        viewModelScope.launch {
            layoutRepository.addAppToHome(app, uiState.value.settings.gridPreset)
        }
    }

    fun duplicateShortcutToHome(app: InstalledApp) {
        viewModelScope.launch {
            layoutRepository.duplicateShortcutToHome(app, uiState.value.settings.gridPreset)
        }
    }

    fun resetHomeLayout() {
        viewModelScope.launch {
            layoutRepository.resetLayout(
                installedApps = uiState.value.installedApps,
                gridPreset = uiState.value.settings.gridPreset
            )
        }
    }

    fun updateIconCornerRadius(radiusDp: Float) {
        viewModelScope.launch { settingsStore.updateIconCornerRadius(radiusDp) }
    }

    fun updateIconSize(sizeDp: Float) {
        viewModelScope.launch { settingsStore.updateIconSize(sizeDp) }
    }

    fun updateGridPreset(preset: GridPreset) {
        viewModelScope.launch {
            settingsStore.updateGridPreset(preset)
            layoutRepository.reflowPagesForGrid(preset)
        }
    }

    fun updateShowLabels(show: Boolean) {
        viewModelScope.launch { settingsStore.updateShowLabels(show) }
    }

    fun updateJiggleEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.updateJiggleEnabled(enabled) }
    }

    fun updateIconPackMode(mode: IconPackMode) {
        viewModelScope.launch { settingsStore.updateIconPackMode(mode) }
    }

    fun updateUseIosIconPack(enabled: Boolean) {
        viewModelScope.launch { settingsStore.updateUseIosIconPack(enabled) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.updateThemeMode(mode) }
    }

    fun updateWallpaperMode(mode: WallpaperMode, customUri: String? = null) {
        viewModelScope.launch { settingsStore.updateWallpaperMode(mode, customUri) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsStore.markOnboardingCompleted() }
    }

    fun createDefaultLauncherRequestIntent(): Intent {
        val ctx = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = ctx.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun createSwitchDefaultLauncherIntent(): Intent {
        return Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createOtherLauncherHomeIntent(): Intent? {
        val ctx = getApplication<Application>()
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val candidates = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.packageManager.queryIntentActivities(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            ctx.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        val other = candidates.firstOrNull { it.activityInfo?.packageName != ctx.packageName }
            ?: return null
        return Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            setClassName(other.activityInfo.packageName, other.activityInfo.name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
    }

    fun createNotificationAccessIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun checkIsDefaultLauncher(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }
}
