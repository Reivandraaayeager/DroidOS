# Aero Home

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF.svg)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg)
![Min SDK](https://img.shields.io/badge/minSdk-26-34A853.svg)

An open-source, iOS-inspired **Liquid Glass** Android Home Screen Launcher built with **Kotlin**, **Jetpack Compose**, **Room**, and **Preferences DataStore**.

---

## Features

- **Liquid Glass & Clear Glass Aesthetics**: Translucent squircle icons and surfaces with 3D optical refraction rim borders, convex meniscus highlights, and `RenderEffect` blur on Android 12+ (with automatic frosted translucent scrim fallback on Android 8–11).
- **Original iOS-Style Core App Icons**: Trademark-free custom-drawn look-alike icons for core apps (Compass Browser, Phone, Messages, Camera, Photos, Settings, Clock, Calendar, Mail, Maps, Notes, Calculator, Music, Weather, Files, Store, Wallet, Contacts, Video) — toggleable anytime in Settings.
- **Cloned & Work Profile Persistence**: Discovers dual/cloned apps (Dual Messenger, Dual Apps, Android Clone Profile) and work-profile apps via `LauncherApps` + `UserManager`, preserving them on the home screen even when a profile is paused or locked. Also supports pinning extra duplicate shortcuts from the App Library.
- **Paged Home Grid & Translucent Dock**: Configurable grid presets (`4 × 5`, `4 × 6`, `5 × 6`) with spring animations, page indicator dots, Clock + Date glass widget on Page 1, and a 4-slot floating dock.
- **Edit Mode, Drag-and-Drop & Smart Folders**: Long-press any icon to enter jiggle mode, remove items with `(-)`, reorder across pages or into the dock, or drop one icon onto another to create and rename folders.
- **App Library & Spotlight Search**: Final page auto-groups all apps by category in cluster cards; swipe down on the home screen (or tap Search) for fuzzy-matched Spotlight Search.
- **Live Notification Badges**: Optional `NotificationListenerService` displays unread count badges on app icons.
- **Liquid Glass Control Center**: Swipe down from the top-right (or tap the top-right pill) for Wi-Fi/Data/Bluetooth/Airplane quick panels, Camera2 Flashlight, Focus/DND, Auto-Rotate, Media playback controls, and vertical brightness & volume sliders.
- **Haptic Touch Quick Actions Menu**: Long-press any app or folder for an instant glass context menu (Customize Icon & Name, Hide & Lock App, Remove, Edit Home, App Info, Uninstall), or keep dragging to rearrange immediately.
- **Smart Stack Widgets**: Page 1 pairs Clock & Date with a swipeable Smart Stack for real-time Battery status, Now Playing media controls, and Device storage glance.
- **Biometric Hidden Apps Vault**: Lock & hide sensitive apps from Home, App Library, and Spotlight behind `BiometricPrompt` (with fallback Vault PIN if no device lock is enrolled).
- **Per-App Custom Rename & Icon**: Rename any app or override its icon with any gallery photo (via Android Photo Picker) or built-in Liquid Glass preset icons.
- **Easy Turn-Off / Switch Back**: Dedicated **"Turn Off & Switch Default Launcher"** button in Launcher Settings (`Settings -> Default Home Launcher`) so you can switch back to your phone's stock launcher in one tap.

---

## Architecture (MVVM + Clean Architecture)

- **`domain/model` & `domain/util`**: Immutable models (`InstalledApp`, `HomeItem`, `HomePage`, `LauncherSettings`, `AppCategory`) and `FuzzyMatcher`.
- **`data/local`**:
  - `LauncherDatabase` / `LauncherDao` / `LauncherEntities` (Room + KSP): Persists home pages, dock pins, folders, and folder children.
  - `SettingsDataStore`: Persists icon style (`Liquid Glass`, `Clear Glass`, `Squircle`, `Original`), iOS-style core icon toggle, corner radius, icon size, grid density, labels, jiggle animation, theme (`System`/`Light`/`Dark`), and wallpaper mode.
- **`data/repository` & `service`**:
  - `AppRepository` & `IosLookAlikeIconRenderer`: App discovery across personal/work/cloned profiles, package & profile broadcast receivers, and Liquid Glass icon rendering.
  - `LayoutRepository`: Seeds, reconciles, and persists layout mutations atomically in Room.
  - `LauncherNotificationListenerService` & `NotificationBadgeRepository`: Tracks live unread notification counts per package.
- **`ui`**: `LauncherViewModel`, `OnboardingScreen`, `LauncherHomeScreen`, `SettingsScreen`, and modular glass UI components.

---

## Build & Generate APK

1. Ensure **JDK 17+** and **Android SDK** (`minSdk 26`, `targetSdk 34`, `compileSdk 36`) are installed.
2. Clone the repository and build the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output APK:
   `app/build/outputs/apk/debug/app-debug.apk`
3. Install directly on a connected device/emulator (optional):
   ```bash
   ./gradlew installDebug
   ```

---

## Usage: Default Launcher & Turning It Off

### Set Aero Home as Default
1. Open **Aero Home**.
2. Tap **Set Default Launcher** on the onboarding screen (or open **Aero Home Settings -> Default Home Launcher -> Set Default**).
3. Choose **Aero Home** in the system prompt.

### Turn Off / Return to Your Phone's Stock Launcher
You don't need to uninstall Aero Home to return to your phone's normal home screen:
1. Long-press an empty space on the home screen and tap **Customize** (or swipe left to **App Library -> Settings icon**, or swipe down in **Spotlight Search** and type `settings` / `off`).
2. Under **Default Home Launcher**, tap **Turn Off & Switch Default Launcher** (opens Android's Home App selector).
3. Select your phone's original launcher (e.g., Pixel Launcher, One UI Home, HyperOS Launcher).

---

## Permissions

- **`<queries>` (`ACTION_MAIN` / `CATEGORY_LAUNCHER`)**: Required on Android 11+ to discover and launch installed apps without requesting `QUERY_ALL_PACKAGES`.
- **`BIND_NOTIFICATION_LISTENER_SERVICE`** *(Optional)*: Enables unread notification badge counts on icons.
- **Android Photo Picker (`PickVisualMedia`)**: Zero-permission image selection for custom wallpapers.

---

## Uninstall

1. Switch your default launcher back to your stock home app (**Aero Home Settings -> Turn Off & Switch Default Launcher**, or **Android Settings -> Apps -> Default apps -> Home app**).
2. Uninstall **Aero Home** from your app drawer or **Android Settings -> Apps -> Aero Home -> Uninstall**.

---

## License

This project is open source and licensed under the [MIT License](LICENSE).
Note: All UI typography uses the open-source **Inter** font, and all themed icons are original trademark-free designs.
