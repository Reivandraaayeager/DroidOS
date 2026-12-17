package com.example.data.repository

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.Window
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.example.service.LauncherNotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class BatteryState(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false,
    val statusText: String = "Charged",
    val temperatureC: Float = 25f
)

data class ConnectivityState(
    val wifiEnabled: Boolean = false,
    val wifiConnected: Boolean = false,
    val cellularConnected: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val airplaneMode: Boolean = false
)

data class MediaNowPlayingState(
    val title: String = "Nothing Playing",
    val artist: String = "Tap play or launch music",
    val isPlaying: Boolean = false,
    val hasActiveSession: Boolean = false,
    val packageName: String? = null,
    val albumArt: ImageBitmap? = null
)

data class DeviceControlState(
    val battery: BatteryState = BatteryState(),
    val connectivity: ConnectivityState = ConnectivityState(),
    val media: MediaNowPlayingState = MediaNowPlayingState(),
    val isTorchOn: Boolean = false,
    val hasFlashlight: Boolean = false,
    val mediaVolume: Int = 5,
    val maxMediaVolume: Int = 15,
    val screenBrightness: Float = 0.65f,
    val canWriteSystemSettings: Boolean = false,
    val isDndActive: Boolean = false,
    val isAutoRotate: Boolean = true,
    val availableStorageGb: Int = 0
)

class DeviceControlRepository(private val context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val batteryManager = context.getSystemService(BatteryManager::class.java)
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val wifiManager = context.applicationContext.getSystemService(WifiManager::class.java)
    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val mediaSessionManager = context.getSystemService(MediaSessionManager::class.java)

    private val _state = MutableStateFlow(DeviceControlState())
    val state: StateFlow<DeviceControlState> = _state.asStateFlow()

    private var torchCameraId: String? = null
    private var listenersRegistered = false
    private var activeMediaController: MediaController? = null

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> updateBatteryFromIntent(intent)
                else -> refreshAll()
            }
        }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _state.value = _state.value.copy(isTorchOn = enabled)
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) {
                _state.value = _state.value.copy(isTorchOn = false)
            }
        }
    }

    init {
        torchCameraId = findFlashCameraId()
        refreshAll()
    }

    fun registerListeners() {
        if (listenersRegistered) return
        listenersRegistered = true

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        }
        val sticky = ContextCompat.registerReceiver(
            context,
            systemReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        sticky?.let { updateBatteryFromIntent(it) }

        runCatching {
            cameraManager?.registerTorchCallback(torchCallback, null)
        }
        refreshAll()
    }

    fun unregisterListeners() {
        if (!listenersRegistered) return
        listenersRegistered = false
        runCatching { context.unregisterReceiver(systemReceiver) }
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
    }

    fun refreshAll() {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val battery = if (batteryIntent != null) {
            parseBatteryIntent(batteryIntent)
        } else {
            val pct = runCatching {
                batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            }.getOrNull()?.takeIf { it in 0..100 } ?: _state.value.battery.levelPercent
            val charging = runCatching { batteryManager?.isCharging }.getOrNull() ?: false
            BatteryState(levelPercent = pct, isCharging = charging, statusText = if (charging) "Charging" else "Battery")
        }

        val connectivity = readConnectivityState()
        val media = readMediaState()
        val curVol = runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrNull() ?: 5
        val maxVol = runCatching { audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrNull()?.coerceAtLeast(1) ?: 15

        val sysBrightness = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 165) / 255f
        }.getOrNull()?.coerceIn(0.05f, 1f) ?: _state.value.screenBrightness

        val dndActive = runCatching {
            val filter = notificationManager?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
            filter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)

        val autoRotate = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1
        }.getOrDefault(true)

        val storageGb = runCatching {
            val freeBytes = File(context.filesDir.absolutePath).usableSpace
            (freeBytes / (1024L * 1024L * 1024L)).toInt()
        }.getOrDefault(0)

        _state.value = _state.value.copy(
            battery = battery,
            connectivity = connectivity,
            media = media,
            hasFlashlight = torchCameraId != null,
            mediaVolume = curVol,
            maxMediaVolume = maxVol,
            screenBrightness = sysBrightness,
            canWriteSystemSettings = Settings.System.canWrite(context),
            isDndActive = dndActive,
            isAutoRotate = autoRotate,
            availableStorageGb = storageGb
        )
    }

    private fun updateBatteryFromIntent(intent: Intent) {
        val parsed = parseBatteryIntent(intent)
        _state.value = _state.value.copy(battery = parsed)
    }

    private fun parseBatteryIntent(intent: Intent): BatteryState {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 250)
        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            else -> "Discharging"
        }
        return BatteryState(
            levelPercent = pct,
            isCharging = isCharging,
            statusText = statusLabel,
            temperatureC = tempTenths / 10f
        )
    }

    private fun readConnectivityState(): ConnectivityState {
        val wifiEnabled = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)
        var wifiConnected = false
        var cellularConnected = false
        runCatching {
            val active = connectivityManager?.activeNetwork
            val caps = active?.let { connectivityManager.getNetworkCapabilities(it) }
            if (caps != null) {
                wifiConnected = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                cellularConnected = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            }
        }
        val btEnabled = runCatching {
            bluetoothManager?.adapter?.isEnabled == true
        }.getOrDefault(false)
        val airplane = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        return ConnectivityState(
            wifiEnabled = wifiEnabled || wifiConnected,
            wifiConnected = wifiConnected,
            cellularConnected = cellularConnected,
            bluetoothEnabled = btEnabled,
            airplaneMode = airplane
        )
    }

    private fun readMediaState(): MediaNowPlayingState {
        if (NotificationBadgeRepository.isPermissionGranted(context)) {
            val component = ComponentName(context, LauncherNotificationListenerService::class.java)
            val controllers = runCatching {
                mediaSessionManager?.getActiveSessions(component)
            }.getOrNull().orEmpty()

            val primary = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()

            activeMediaController = primary
            if (primary != null) {
                val meta = primary.metadata
                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() } ?: primary.packageName.substringAfterLast('.')
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() } ?: "Now Playing"
                val artBmp = (meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART))?.asImageBitmap()
                val playing = primary.playbackState?.state == PlaybackState.STATE_PLAYING
                return MediaNowPlayingState(
                    title = title,
                    artist = artist,
                    isPlaying = playing,
                    hasActiveSession = true,
                    packageName = primary.packageName,
                    albumArt = artBmp
                )
            }
        }

        val musicActive = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)
        return MediaNowPlayingState(
            title = if (musicActive) "Playing Audio" else "Not Playing",
            artist = if (musicActive) "System Media" else "Tap play to resume",
            isPlaying = musicActive,
            hasActiveSession = musicActive,
            packageName = null,
            albumArt = null
        )
    }

    private fun findFlashCameraId(): String? {
        val mgr = cameraManager ?: return null
        return runCatching {
            mgr.cameraIdList.firstOrNull { id ->
                val chars = mgr.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: mgr.cameraIdList.firstOrNull { id ->
                mgr.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    fun toggleFlashlight(): Boolean {
        val id = torchCameraId ?: findFlashCameraId()?.also { torchCameraId = it } ?: return false
        val next = !_state.value.isTorchOn
        return runCatching {
            cameraManager?.setTorchMode(id, next)
            _state.value = _state.value.copy(isTorchOn = next)
            true
        }.getOrDefault(false)
    }

    fun setMediaVolume(volume: Int) {
        val max = _state.value.maxMediaVolume.coerceAtLeast(1)
        val clamped = volume.coerceIn(0, max)
        runCatching {
            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
            _state.value = _state.value.copy(mediaVolume = clamped)
        }
    }

    fun setScreenBrightness(window: Window?, fraction: Float) {
        val clamped = fraction.coerceIn(0.05f, 1f)
        _state.value = _state.value.copy(screenBrightness = clamped)
        window?.let { w ->
            val lp = w.attributes
            lp.screenBrightness = clamped
            w.attributes = lp
        }
        if (Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    (clamped * 255).toInt().coerceIn(10, 255)
                )
            }
        }
    }

    fun togglePlayPause() {
        val controller = activeMediaController
        if (controller != null) {
            val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (isPlaying) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
            _state.value = _state.value.copy(
                media = _state.value.media.copy(isPlaying = !isPlaying)
            )
            return
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        val nowPlaying = !_state.value.media.isPlaying
        _state.value = _state.value.copy(
            media = _state.value.media.copy(
                isPlaying = nowPlaying,
                title = if (nowPlaying) "Playing Audio" else "Paused"
            )
        )
    }

    fun skipNext() {
        val controller = activeMediaController
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun skipPrevious() {
        val controller = activeMediaController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        runCatching {
            audioManager?.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager?.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    fun toggleAutoRotateOrOpenSettings(): Intent? {
        if (Settings.System.canWrite(context)) {
            val next = !_state.value.isAutoRotate
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION,
                    if (next) 1 else 0
                )
                _state.value = _state.value.copy(isAutoRotate = next)
            }
            return null
        }
        return Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun toggleDndOrOpenSettings(): Intent? {
        val nm = notificationManager
        if (nm != null && nm.isNotificationPolicyAccessGranted) {
            val next = !_state.value.isDndActive
            runCatching {
                nm.setInterruptionFilter(
                    if (next) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    else NotificationManager.INTERRUPTION_FILTER_ALL
                )
                _state.value = _state.value.copy(isDndActive = next)
            }
            return null
        }
        return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createWifiPanelIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createInternetPanelIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createBluetoothSettingsIntent(): Intent {
        return Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createAirplaneSettingsIntent(): Intent {
        return Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createTimerIntent(): Intent {
        return Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createWriteSettingsIntent(): Intent {
        return Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun getAvailableRamMb(): Int {
        val am = context.getSystemService(ActivityManager::class.java) ?: return 0
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return (info.availMem / (1024L * 1024L)).toInt()
    }
}
