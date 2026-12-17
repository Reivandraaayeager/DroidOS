package com.example.ui.viewmodel

import android.app.Application
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ContainerType
import com.example.data.local.LauncherDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AppRepository
import com.example.data.repository.DeviceControlRepository
import com.example.data.repository.DeviceControlState
import com.example.data.repository.LayoutRepository
import com.example.data.repository.NotificationBadgeRepository
import com.example.domain.model.AppCustomization
import com.example.domain.model.CustomIconType
import com.example.domain.model.FolderAppItem
import com.example.domain.model.GridPreset
import com.example.domain.model.HomeItem
import com.example.domain.model.HomePage
import com.example.domain.model.IconPackMode
import com.example.domain.model.InstalledApp
import com.example.domain.model.LauncherSettings
import com.example.domain.model.ThemeMode
import com.example.domain.model.WallpaperMode
import com.example.domain.model.WidgetStyle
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
    val rawInstalledAppsByKey: Map<String, InstalledApp> = emptyMap(),
    val hiddenApps: List<InstalledApp> = emptyList(),
    val hiddenAppKeys: Set<String> = emptySet(),
    val customizations: Map<String, AppCustomization> = emptyMap(),
    val pages: List<HomePage> = listOf(HomePage(0, emptyList())),
    val dockItems: List<HomeItem.AppShortcut> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
    val badgeCounts: Map<String, Int> = emptyMap(),
    val deviceControl: DeviceControlState = DeviceControlState(),
    val isDefaultLauncher: Boolean = false,
    val isNotificationAccessGranted: Boolean = false,
    val isEditMode: Boolean = false,
    val isSpotlightOpen: Boolean = false,
    val isControlCenterOpen: Boolean = false,
    val isHiddenVaultOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val openFolderId: String? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LauncherDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    val appRepository = AppRepository(application)
    val deviceControlRepository = DeviceControlRepository(application)
    private val layoutRepository = LayoutRepository(database.launcherDao())

    private val knownPackageKeys = mutableSetOf<String>()
    private var initialSyncCompleted = false

    private val _isEditMode = MutableStateFlow(false)
    private val _isSpotlightOpen = MutableStateFlow(false)
    private val _isControlCenterOpen = MutableStateFlow(false)
    private val _isHiddenVaultOpen = MutableStateFlow(false)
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
    private val customizationsFlow = layoutRepository.observeAppCustomizations()
    private val hiddenKeysFlow = layoutRepository.observeHiddenAppKeys()

    private data class OverlayFlags(
        val isLoading: Boolean,
        val isDefault: Boolean,
        val isNotifGranted: Boolean,
        val isEditMode: Boolean,
        val isSpotlightOpen: Boolean,
        val isControlCenterOpen: Boolean,
        val isHiddenVaultOpen: Boolean,
        val isSettingsOpen: Boolean,
        val openFolderId: String?
    )

    private val systemOverlayFlagsFlow = combine(
        _isLoading,
        _isDefaultLauncher,
        _isNotificationGranted,
        _isEditMode
    ) { isLoading, isDefault, isNotifGranted, isEditMode ->
        listOf(isLoading, isDefault, isNotifGranted, isEditMode)
    }

    private val modalOverlayFlagsFlow = combine(
        _isSpotlightOpen,
        _isControlCenterOpen,
        _isHiddenVaultOpen,
        _isSettingsOpen,
        _openFolderId
    ) { spotlight, controlCenter, hiddenVault, settingsOpen, folderId ->
        OverlayFlags(
            isLoading = true,
            isDefault = false,
            isNotifGranted = false,
            isEditMode = false,
            isSpotlightOpen = spotlight,
            isControlCenterOpen = controlCenter,
            isHiddenVaultOpen = hiddenVault,
            isSettingsOpen = settingsOpen,
            openFolderId = folderId
        )
    }

    private val overlayFlagsFlow = combine(
        systemOverlayFlagsFlow,
        modalOverlayFlagsFlow
    ) { sys, modal ->
        modal.copy(
            isLoading = sys[0],
            isDefault = sys[1],
            isNotifGranted = sys[2],
            isEditMode = sys[3]
        )
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        appRepository.installedApps,
        layoutFlow,
        settingsFlow,
        NotificationBadgeRepository.badgeCounts,
        customizationsFlow,
        hiddenKeysFlow,
        deviceControlRepository.state,
        overlayFlagsFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val rawApps = values[0] as List<InstalledApp>
        val layout = values[1] as com.example.data.repository.PersistedLayout
        val settings = values[2] as LauncherSettings
        @Suppress("UNCHECKED_CAST")
        val badges = values[3] as Map<String, Int>
        @Suppress("UNCHECKED_CAST")
        val customizations = values[4] as Map<String, AppCustomization>
        @Suppress("UNCHECKED_CAST")
        val hiddenKeys = values[5] as Set<String>
        val controlState = values[6] as DeviceControlState
        val flags = values[7] as OverlayFlags

        val rawMap = rawApps.associateBy { it.uniqueKey }
        val visibleApps = rawApps
            .filter { it.uniqueKey !in hiddenKeys }
            .map { app ->
                val customLabel = customizations[app.uniqueKey]?.customLabel
                if (!customLabel.isNullOrBlank()) app.copy(label = customLabel) else app
            }
        val hiddenApps = rawApps
            .filter { it.uniqueKey in hiddenKeys }
            .map { app ->
                val customLabel = customizations[app.uniqueKey]?.customLabel
                if (!customLabel.isNullOrBlank()) app.copy(label = customLabel) else app
            }

        LauncherUiState(
            isLoading = flags.isLoading,
            installedApps = visibleApps,
            installedAppsByKey = visibleApps.associateBy { it.uniqueKey },
            rawInstalledAppsByKey = rawMap,
            hiddenApps = hiddenApps,
            hiddenAppKeys = hiddenKeys,
            customizations = customizations,
            pages = layout.pages.ifEmpty { listOf(HomePage(0, emptyList())) },
            dockItems = layout.dockItems,
            settings = settings,
            badgeCounts = badges,
            deviceControl = controlState,
            isDefaultLauncher = flags.isDefault,
            isNotificationAccessGranted = flags.isNotifGranted,
            isEditMode = flags.isEditMode,
            isSpotlightOpen = flags.isSpotlightOpen,
            isControlCenterOpen = flags.isControlCenterOpen,
            isHiddenVaultOpen = flags.isHiddenVaultOpen,
            isSettingsOpen = flags.isSettingsOpen,
            openFolderId = flags.openFolderId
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
        deviceControlRepository.registerListeners()
        refreshInstalledApps()
    }

    override fun onCleared() {
        super.onCleared()
        appRepository.unregisterListeners()
        deviceControlRepository.unregisterListeners()
    }

    fun refreshSystemPermissions() {
        val ctx = getApplication<Application>()
        _isDefaultLauncher.value = checkIsDefaultLauncher(ctx)
        _isNotificationGranted.value = NotificationBadgeRepository.isPermissionGranted(ctx)
        deviceControlRepository.refreshAll()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = appRepository.loadInstalledApps()
            val activeSerials = appRepository.activeProfileSerials
            val currentPreset = settingsStore.settingsFlow.first().gridPreset
            val hiddenKeys = hiddenKeysFlow.first()

            if (!initialSyncCompleted) {
                initialSyncCompleted = true
                knownPackageKeys.addAll(apps.map { it.uniqueKey })
                layoutRepository.syncWithInstalledApps(apps, currentPreset, activeSerials)
            } else {
                val newlyInstalled = apps.filter { it.uniqueKey !in knownPackageKeys && it.uniqueKey !in hiddenKeys }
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
        _isControlCenterOpen.value = false
        _isHiddenVaultOpen.value = false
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
        if (open) {
            _openFolderId.value = null
            _isControlCenterOpen.value = false
        }
    }

    fun setControlCenterOpen(open: Boolean) {
        if (open) {
            deviceControlRepository.refreshAll()
            _isSpotlightOpen.value = false
            _openFolderId.value = null
        }
        _isControlCenterOpen.value = open
    }

    fun setHiddenVaultOpen(open: Boolean) {
        _isHiddenVaultOpen.value = open
        if (open) {
            _isSpotlightOpen.value = false
            _isControlCenterOpen.value = false
        }
    }

    fun setSettingsOpen(open: Boolean) {
        _isSettingsOpen.value = open
        if (open) {
            _isEditMode.value = false
            _isSpotlightOpen.value = false
            _isControlCenterOpen.value = false
            _isHiddenVaultOpen.value = false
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

    fun hideApp(app: InstalledApp) {
        viewModelScope.launch {
            layoutRepository.hideApp(app.uniqueKey)
        }
    }

    fun unhideApp(app: InstalledApp) {
        viewModelScope.launch {
            layoutRepository.unhideApp(app.uniqueKey)
            layoutRepository.addAppToHome(app, uiState.value.settings.gridPreset)
        }
    }

    fun saveAppCustomization(
        uniqueKey: String,
        customLabel: String?,
        iconType: CustomIconType?,
        iconValue: String?,
        defaultSystemLabel: String
    ) {
        viewModelScope.launch {
            val previous = uiState.value.customizations[uniqueKey]
            if (previous?.customIconType == CustomIconType.PHOTO &&
                previous.customIconValue != null &&
                previous.customIconValue != iconValue
            ) {
                appRepository.deleteCustomPhotoFile(previous.customIconValue)
            }
            layoutRepository.saveAppCustomization(
                uniqueKey = uniqueKey,
                customLabel = customLabel,
                customIconType = iconType,
                customIconValue = iconValue,
                defaultSystemLabel = defaultSystemLabel
            )
            appRepository.invalidateAppIcon(uniqueKey)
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

    fun updateWidgetStyle(style: WidgetStyle) {
        viewModelScope.launch { settingsStore.updateWidgetStyle(style) }
    }

    fun updateShowControlCenterPill(show: Boolean) {
        viewModelScope.launch { settingsStore.updateShowControlCenterPill(show) }
    }

    fun updateVaultPinHash(pinHash: String?) {
        viewModelScope.launch { settingsStore.updateVaultPinHash(pinHash) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsStore.markOnboardingCompleted() }
    }

    fun createClockIntent(): Intent {
        return Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createBatterySettingsIntent(): Intent {
        return Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
