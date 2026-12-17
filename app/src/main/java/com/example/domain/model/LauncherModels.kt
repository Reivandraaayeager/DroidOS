package com.example.domain.model

import android.content.ComponentName
import android.os.UserHandle

enum class AppCategory(val displayName: String) {
    SOCIAL("Social"),
    GAMES("Games"),
    PRODUCTIVITY("Productivity & Finance"),
    UTILITIES("Utilities"),
    ENTERTAINMENT("Entertainment"),
    CREATIVITY("Creativity"),
    SHOPPING("Shopping & Food"),
    NEWS("Information & Reading"),
    SYSTEM("System & Tools"),
    OTHER("Other")
}

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val isWorkProfile: Boolean = false,
    val isClonedProfile: Boolean = false,
    val userSerialNumber: Long = 0L,
    val userHandle: UserHandle? = null,
    val isDisabled: Boolean = false
) {
    val componentName: ComponentName
        get() = ComponentName(packageName, activityName)

    val uniqueKey: String
        get() = "$packageName/$activityName@$userSerialNumber"
}

sealed interface HomeItem {
    val id: String
    val positionIndex: Int
    val label: String

    data class AppShortcut(
        override val id: String,
        override val positionIndex: Int,
        val packageName: String,
        val activityName: String,
        val userSerialNumber: Long,
        override val label: String
    ) : HomeItem {
        val uniqueKey: String
            get() = "$packageName/$activityName@$userSerialNumber"
    }

    data class AppFolder(
        override val id: String,
        override val positionIndex: Int,
        override val label: String,
        val children: List<FolderAppItem>
    ) : HomeItem
}

data class FolderAppItem(
    val id: String,
    val folderId: String,
    val packageName: String,
    val activityName: String,
    val userSerialNumber: Long,
    val label: String,
    val positionIndex: Int
) {
    val uniqueKey: String
        get() = "$packageName/$activityName@$userSerialNumber"
}

data class HomePage(
    val pageIndex: Int,
    val items: List<HomeItem>
)

enum class IconPackMode(val displayName: String) {
    LIQUID_GLASS("Liquid Glass"),
    LIQUID_CLEAR("Clear Glass"),
    SQUIRCLE_MASK("Squircle"),
    ORIGINAL("Original")
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class WallpaperMode(val displayName: String) {
    SYSTEM("System Wallpaper"),
    AERO_ART("Aero Silk"),
    CUSTOM_PHOTO("Custom Photo")
}

enum class GridPreset(val columns: Int, val rows: Int, val displayName: String) {
    COMPACT_4X5(4, 5, "4 × 5"),
    STANDARD_4X6(4, 6, "4 × 6"),
    DENSE_5X6(5, 6, "5 × 6")
}

enum class WidgetStyle(val displayName: String) {
    CLOCK_AND_SMART_STACK("Clock + Smart Stack"),
    CLOCK_ONLY("Classic Clock")
}

enum class CustomIconType {
    PHOTO,
    PRESET
}

data class AppCustomization(
    val uniqueKey: String,
    val customLabel: String? = null,
    val customIconType: CustomIconType? = null,
    val customIconValue: String? = null
)

data class LauncherSettings(
    val iconCornerRadiusDp: Float = 16f,
    val iconSizeDp: Float = 58f,
    val gridPreset: GridPreset = GridPreset.STANDARD_4X6,
    val showLabels: Boolean = true,
    val jiggleEnabled: Boolean = true,
    val iconPackMode: IconPackMode = IconPackMode.LIQUID_GLASS,
    val useIosIconPack: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val wallpaperMode: WallpaperMode = WallpaperMode.SYSTEM,
    val customWallpaperUri: String? = null,
    val hasCompletedOnboarding: Boolean = false,
    val widgetStyle: WidgetStyle = WidgetStyle.CLOCK_AND_SMART_STACK,
    val showControlCenterPill: Boolean = true,
    val vaultPinHash: String? = null
)
