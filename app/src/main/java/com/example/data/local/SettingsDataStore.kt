package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.GridPreset
import com.example.domain.model.IconPackMode
import com.example.domain.model.LauncherSettings
import com.example.domain.model.ThemeMode
import com.example.domain.model.WallpaperMode
import com.example.domain.model.WidgetStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ICON_CORNER_RADIUS = floatPreferencesKey("icon_corner_radius")
        val ICON_SIZE = floatPreferencesKey("icon_size")
        val GRID_PRESET = stringPreferencesKey("grid_preset")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val JIGGLE_ENABLED = booleanPreferencesKey("jiggle_enabled")
        val ICON_PACK_MODE = stringPreferencesKey("icon_pack_mode")
        val USE_IOS_ICON_PACK = booleanPreferencesKey("use_ios_icon_pack")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val WIDGET_STYLE = stringPreferencesKey("widget_style")
        val SHOW_CONTROL_CENTER_PILL = booleanPreferencesKey("show_control_center_pill")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
    }

    val settingsFlow: Flow<LauncherSettings> = context.settingsDataStore.data.map { prefs ->
        LauncherSettings(
            iconCornerRadiusDp = prefs[Keys.ICON_CORNER_RADIUS] ?: 16f,
            iconSizeDp = prefs[Keys.ICON_SIZE] ?: 58f,
            gridPreset = prefs[Keys.GRID_PRESET]?.let { name ->
                GridPreset.entries.firstOrNull { it.name == name }
            } ?: GridPreset.STANDARD_4X6,
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            jiggleEnabled = prefs[Keys.JIGGLE_ENABLED] ?: true,
            iconPackMode = prefs[Keys.ICON_PACK_MODE]?.let { name ->
                IconPackMode.entries.firstOrNull { it.name == name }
            } ?: IconPackMode.LIQUID_GLASS,
            useIosIconPack = prefs[Keys.USE_IOS_ICON_PACK] ?: true,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.SYSTEM,
            wallpaperMode = prefs[Keys.WALLPAPER_MODE]?.let { name ->
                WallpaperMode.entries.firstOrNull { it.name == name }
            } ?: WallpaperMode.SYSTEM,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            widgetStyle = prefs[Keys.WIDGET_STYLE]?.let { name ->
                WidgetStyle.entries.firstOrNull { it.name == name }
            } ?: WidgetStyle.CLOCK_AND_SMART_STACK,
            showControlCenterPill = prefs[Keys.SHOW_CONTROL_CENTER_PILL] ?: true,
            vaultPinHash = prefs[Keys.VAULT_PIN_HASH]
        )
    }

    suspend fun updateIconCornerRadius(radiusDp: Float) {
        context.settingsDataStore.edit { it[Keys.ICON_CORNER_RADIUS] = radiusDp }
    }

    suspend fun updateIconSize(sizeDp: Float) {
        context.settingsDataStore.edit { it[Keys.ICON_SIZE] = sizeDp }
    }

    suspend fun updateGridPreset(preset: GridPreset) {
        context.settingsDataStore.edit { it[Keys.GRID_PRESET] = preset.name }
    }

    suspend fun updateShowLabels(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_LABELS] = show }
    }

    suspend fun updateJiggleEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.JIGGLE_ENABLED] = enabled }
    }

    suspend fun updateIconPackMode(mode: IconPackMode) {
        context.settingsDataStore.edit { it[Keys.ICON_PACK_MODE] = mode.name }
    }

    suspend fun updateUseIosIconPack(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.USE_IOS_ICON_PACK] = enabled }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateWallpaperMode(mode: WallpaperMode, customUri: String? = null) {
        context.settingsDataStore.edit {
            it[Keys.WALLPAPER_MODE] = mode.name
            if (customUri != null) {
                it[Keys.CUSTOM_WALLPAPER_URI] = customUri
            }
        }
    }

    suspend fun markOnboardingCompleted() {
        context.settingsDataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = true }
    }

    suspend fun updateWidgetStyle(style: WidgetStyle) {
        context.settingsDataStore.edit { it[Keys.WIDGET_STYLE] = style.name }
    }

    suspend fun updateShowControlCenterPill(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_CONTROL_CENTER_PILL] = show }
    }

    suspend fun updateVaultPinHash(pinHash: String?) {
        context.settingsDataStore.edit {
            if (pinHash == null) {
                it.remove(Keys.VAULT_PIN_HASH)
            } else {
                it[Keys.VAULT_PIN_HASH] = pinHash
            }
        }
    }
}
