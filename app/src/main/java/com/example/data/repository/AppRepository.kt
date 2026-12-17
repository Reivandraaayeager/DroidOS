package com.example.data.repository

import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.example.domain.model.AppCategory
import com.example.domain.model.CustomIconType
import com.example.domain.model.IconPackMode
import com.example.domain.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val launcherApps: LauncherApps? = context.getSystemService(LauncherApps::class.java)
    private val userManager: UserManager? = context.getSystemService(UserManager::class.java)

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    @Volatile
    var activeProfileSerials: Set<Long> = emptySet()
        private set

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val activityInfoCache = ConcurrentHashMap<String, LauncherActivityInfo>()

    private var receiversRegistered = false

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshAppsAsyncFallback()
        }
    }

    private val profileChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshAppsAsyncFallback()
        }
    }

    private val launcherAppsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            invalidatePackageIcons(packageName)
            refreshAppsAsyncFallback()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            invalidatePackageIcons(packageName)
            refreshAppsAsyncFallback()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            invalidatePackageIcons(packageName)
            refreshAppsAsyncFallback()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            packageNames?.forEach { invalidatePackageIcons(it) }
            refreshAppsAsyncFallback()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            // Keep cached icons intact while profile/packages are temporarily unavailable
            refreshAppsAsyncFallback()
        }
    }

    private var onExternalRefreshRequested: (() -> Unit)? = null

    fun registerListeners(onRefreshNeeded: () -> Unit) {
        onExternalRefreshRequested = onRefreshNeeded
        if (receiversRegistered) return
        receiversRegistered = true

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            context,
            packageChangeReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        val profileFilter = IntentFilter().apply {
            addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
            addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
            addAction(Intent.ACTION_USER_UNLOCKED)
            addAction("android.intent.action.PROFILE_ADDED")
            addAction("android.intent.action.PROFILE_REMOVED")
        }
        ContextCompat.registerReceiver(
            context,
            profileChangeReceiver,
            profileFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        try {
            launcherApps?.registerCallback(launcherAppsCallback)
        } catch (_: Exception) {
        }
    }

    fun unregisterListeners() {
        if (!receiversRegistered) return
        receiversRegistered = false
        try {
            context.unregisterReceiver(packageChangeReceiver)
        } catch (_: Exception) {
        }
        try {
            context.unregisterReceiver(profileChangeReceiver)
        } catch (_: Exception) {
        }
        try {
            launcherApps?.unregisterCallback(launcherAppsCallback)
        } catch (_: Exception) {
        }
    }

    private fun refreshAppsAsyncFallback() {
        onExternalRefreshRequested?.invoke()
    }

    private fun invalidatePackageIcons(packageName: String?) {
        if (packageName == null) return
        iconCache.keys.filter { it.startsWith("$packageName/") }.forEach { iconCache.remove(it) }
        activityInfoCache.keys.filter { it.startsWith("$packageName/") }.forEach { activityInfoCache.remove(it) }
    }

    suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val resultMap = LinkedHashMap<String, InstalledApp>()
        val myPackage = context.packageName
        val myUser = Process.myUserHandle()
        val seenSerials = mutableSetOf<Long>()

        // Primary, work, and dual/cloned profile discovery via LauncherApps
        val profiles = try {
            userManager?.userProfiles ?: listOf(myUser)
        } catch (_: Exception) {
            listOf(myUser)
        }

        for (profile in profiles) {
            val serial = try {
                userManager?.getSerialNumberForUser(profile) ?: 0L
            } catch (_: Exception) {
                0L
            }
            val isSecondary = profile != myUser
            val isManaged = if (isSecondary && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    userManager?.isManagedProfile == true && profile != myUser
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }
            val isClone = isSecondary && !isManaged

            val activities = try {
                launcherApps?.getActivityList(null, profile) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }

            if (activities.isNotEmpty()) {
                seenSerials.add(serial)
            }

            for (info in activities) {
                val component = info.componentName
                if (component.packageName == myPackage) continue
                val appInfo = info.applicationInfo
                if (!appInfo.enabled) continue

                val safeLabel = resolveSafeLabel(info.label, component.packageName)
                val app = InstalledApp(
                    packageName = component.packageName,
                    activityName = component.className,
                    label = safeLabel,
                    category = resolveCategory(appInfo, safeLabel),
                    isWorkProfile = isManaged,
                    isClonedProfile = isClone,
                    userSerialNumber = serial,
                    userHandle = profile,
                    isDisabled = !appInfo.enabled
                )
                resultMap[app.uniqueKey] = app
                activityInfoCache[app.uniqueKey] = info
            }
        }
        activeProfileSerials = seenSerials

        // Also query via PackageManager.queryIntentActivities to guarantee full personal-profile coverage
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolvedList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(mainIntent, 0)
        }

        val personalSerial = try {
            userManager?.getSerialNumberForUser(myUser) ?: 0L
        } catch (_: Exception) {
            0L
        }

        for (resolveInfo in resolvedList) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == myPackage) continue
            val appInfo = activityInfo.applicationInfo ?: continue

            val compName = ComponentName(pkg, activityInfo.name)
            val componentState = try {
                packageManager.getComponentEnabledSetting(compName)
            } catch (_: Exception) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
            val isDisabled = !appInfo.enabled ||
                !activityInfo.enabled ||
                componentState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                componentState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER

            if (isDisabled) continue

            val key = "$pkg/${activityInfo.name}@$personalSerial"
            if (!resultMap.containsKey(key)) {
                val rawLabel = try {
                    resolveInfo.loadLabel(packageManager)
                } catch (_: Exception) {
                    null
                }
                val safeLabel = resolveSafeLabel(rawLabel, pkg)
                resultMap[key] = InstalledApp(
                    packageName = pkg,
                    activityName = activityInfo.name,
                    label = safeLabel,
                    category = resolveCategory(appInfo, safeLabel),
                    isWorkProfile = false,
                    userSerialNumber = personalSerial,
                    userHandle = myUser,
                    isDisabled = false
                )
            }
        }

        val sorted = resultMap.values.sortedBy { it.label.lowercase() }
        _installedApps.value = sorted
        sorted
    }

    fun invalidateAppIcon(uniqueKey: String) {
        iconCache.keys.filter { it.startsWith("$uniqueKey#") }.forEach { iconCache.remove(it) }
    }

    suspend fun saveCustomPhotoIcon(uniqueKey: String, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "custom_icons").apply { mkdirs() }
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(uniqueKey.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
                .take(24)
            val targetFile = File(dir, "icon_${digest}_${System.currentTimeMillis()}.png")

            val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    val w = info.size.width.coerceAtLeast(1)
                    val h = info.size.height.coerceAtLeast(1)
                    val maxDim = maxOf(w, h)
                    if (maxDim > 256) {
                        val scale = 256f / maxDim
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } ?: return@withContext null

            val squareSize = 256
            val minSide = minOf(decoded.width, decoded.height).coerceAtLeast(1)
            val cropX = (decoded.width - minSide) / 2
            val cropY = (decoded.height - minSide) / 2
            val cropped = Bitmap.createBitmap(decoded, cropX, cropY, minSide, minSide)
            val finalBmp = Bitmap.createScaledBitmap(cropped, squareSize, squareSize, true)

            FileOutputStream(targetFile).use { out ->
                finalBmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (cropped !== decoded && !cropped.isRecycled) cropped.recycle()
            if (finalBmp !== cropped && !finalBmp.isRecycled) finalBmp.recycle()
            if (!decoded.isRecycled) decoded.recycle()

            invalidateAppIcon(uniqueKey)
            targetFile.absolutePath
        }.getOrNull()
    }

    fun deleteCustomPhotoFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == "custom_icons") {
                file.delete()
            }
        }
    }

    suspend fun loadIconBitmap(
        uniqueKey: String,
        packageName: String,
        activityName: String,
        label: String,
        iconPackMode: IconPackMode,
        useIosIconPack: Boolean,
        customIconType: CustomIconType? = null,
        customIconValue: String? = null
    ): ImageBitmap? = withContext(Dispatchers.Default) {
        val cacheKey = "$uniqueKey#${iconPackMode.name}#$useIosIconPack#${customIconType?.name.orEmpty()}#${customIconValue.orEmpty()}"
        iconCache[cacheKey]?.let { return@withContext it }

        // 1. User per-app custom icon override (Photo or Preset)
        if (customIconType == CustomIconType.PHOTO && !customIconValue.isNullOrBlank()) {
            val file = File(customIconValue)
            if (file.exists()) {
                val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                if (bmp != null) {
                    val img = bmp.asImageBitmap()
                    iconCache[cacheKey] = img
                    return@withContext img
                }
            }
        } else if (customIconType == CustomIconType.PRESET && !customIconValue.isNullOrBlank()) {
            val preset = IosLookAlikeIconRenderer.CoreIconKind.entries.firstOrNull { it.name == customIconValue }
            if (preset != null) {
                val rendered = IosLookAlikeIconRenderer.renderPresetIcon(
                    kind = preset,
                    size = 192,
                    translucentAlpha = if (iconPackMode == IconPackMode.LIQUID_GLASS) 186 else 255,
                    clearMode = iconPackMode == IconPackMode.LIQUID_CLEAR
                )
                val img = rendered.asImageBitmap()
                iconCache[cacheKey] = img
                return@withContext img
            }
        }

        // 2. Built-in iOS-style core app pack
        if (useIosIconPack && iconPackMode != IconPackMode.ORIGINAL) {
            val themed = IosLookAlikeIconRenderer.tryRenderThemedIcon(
                packageName = packageName,
                label = label,
                size = 192,
                translucentAlpha = if (iconPackMode == IconPackMode.LIQUID_GLASS) 186 else 255,
                clearMode = iconPackMode == IconPackMode.LIQUID_CLEAR
            )
            if (themed != null) {
                val img = themed.asImageBitmap()
                iconCache[cacheKey] = img
                return@withContext img
            }
        }

        val drawable = try {
            val cachedActivity = activityInfoCache[uniqueKey]
            cachedActivity?.getBadgedIcon(0)
                ?: packageManager.getActivityIcon(ComponentName(packageName, activityName))
        } catch (_: Exception) {
            try {
                packageManager.getApplicationIcon(packageName)
            } catch (_: Exception) {
                null
            }
        } ?: return@withContext null

        val rendered = renderIconToBitmap(drawable, iconPackMode)
        val imageBitmap = rendered.asImageBitmap()
        iconCache[cacheKey] = imageBitmap
        imageBitmap
    }

    fun launchApp(app: InstalledApp, sourceBounds: android.graphics.Rect? = null): Boolean {
        val options = if (sourceBounds != null) {
            ActivityOptions.makeClipRevealAnimation(
                android.view.View(context),
                sourceBounds.left,
                sourceBounds.top,
                sourceBounds.width(),
                sourceBounds.height()
            )
        } else {
            null
        }

        val profile = app.userHandle
        if (profile != null && launcherApps != null) {
            try {
                launcherApps.startMainActivity(
                    app.componentName,
                    profile,
                    sourceBounds,
                    options?.toBundle()
                )
                return true
            } catch (_: Exception) {
            }
        }

        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = app.componentName
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            context.startActivity(intent, options?.toBundle())
            true
        } catch (_: Exception) {
            try {
                val fallback = packageManager.getLaunchIntentForPackage(app.packageName)
                    ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                if (fallback != null) {
                    context.startActivity(fallback)
                    true
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun renderIconToBitmap(drawable: Drawable, mode: IconPackMode): Bitmap {
        val size = 192
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (mode == IconPackMode.ORIGINAL) {
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            return bitmap
        }

        if (mode == IconPackMode.LIQUID_GLASS || mode == IconPackMode.LIQUID_CLEAR) {
            return renderLiquidGlassBitmap(drawable, size, clearMode = mode == IconPackMode.LIQUID_CLEAR)
        }

        // Classic Squircle mode: render adaptive icons edge-to-edge on a solid backing,
        // and frame legacy icons cleanly onto a crisp solid backing.
        if (drawable is AdaptiveIconDrawable) {
            val bg = drawable.background
            val fg = drawable.foreground
            canvas.drawColor(Color.WHITE)

            val inset = (size * 0.22f).toInt()
            bg?.apply {
                setBounds(-inset, -inset, size + inset, size + inset)
                draw(canvas)
            }
            fg?.apply {
                setBounds(-inset, -inset, size + inset, size + inset)
                draw(canvas)
            }
        } else {
            val rawBmp = drawableToRawBitmap(drawable, size)
            val cornerOpaque = isCornerOpaque(rawBmp)
            if (cornerOpaque) {
                canvas.drawBitmap(rawBmp, 0f, 0f, null)
            } else {
                val bgColor = extractDominantTintOrWhite(rawBmp)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                val pad = (size * 0.14f).toInt()
                drawable.setBounds(pad, pad, size - pad, size - pad)
                drawable.draw(canvas)
            }
            if (rawBmp != bitmap && !rawBmp.isRecycled) {
                rawBmp.recycle()
            }
        }
        return bitmap
    }

    private fun renderLiquidGlassBitmap(
        drawable: Drawable,
        size: Int,
        clearMode: Boolean
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inset = (size * 0.21f).toInt()

        if (drawable is AdaptiveIconDrawable) {
            val bg = drawable.background
            val fg = drawable.foreground

            if (!clearMode && bg != null) {
                // Render adaptive background with translucent glass opacity so wallpaper refracts through
                val bgBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val bgCanvas = Canvas(bgBmp)
                bg.setBounds(-inset, -inset, size + inset, size + inset)
                bg.draw(bgCanvas)

                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = 165 // ~65% translucent colored glass tint
                }
                canvas.drawBitmap(bgBmp, 0f, 0f, bgPaint)
                bgBmp.recycle()
            } else {
                // Clear Glass base: soft luminous frosted glass tint
                val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(if (clearMode) 52 else 110, 255, 255, 255)
                }
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), clearPaint)
            }

            if (fg != null) {
                val fgBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val fgCanvas = Canvas(fgBmp)
                fg.setBounds(-inset, -inset, size + inset, size + inset)
                fg.draw(fgCanvas)

                // Soft floating shadow behind the foreground symbol inside the glass
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = 72
                    colorFilter = android.graphics.PorterDuffColorFilter(
                        Color.BLACK,
                        android.graphics.PorterDuff.Mode.SRC_IN
                    )
                }
                canvas.drawBitmap(fgBmp, 0f, 3.5f, shadowPaint)

                // Crisp foreground glyph (brightened slightly in Clear Glass mode)
                val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    if (clearMode) {
                        val cm = android.graphics.ColorMatrix().apply { setSaturation(0.28f) }
                        colorFilter = android.graphics.ColorMatrixColorFilter(cm)
                        alpha = 242
                    }
                }
                canvas.drawBitmap(fgBmp, 0f, 0f, fgPaint)
                fgBmp.recycle()
            }
        } else {
            val rawBmp = drawableToRawBitmap(drawable, size)
            val cornerOpaque = isCornerOpaque(rawBmp)

            if (cornerOpaque) {
                // Translucent glass pass over full-bleed legacy icon
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = if (clearMode) 175 else 210
                    if (clearMode) {
                        val cm = android.graphics.ColorMatrix().apply { setSaturation(0.25f) }
                        colorFilter = android.graphics.ColorMatrixColorFilter(cm)
                    }
                }
                canvas.drawBitmap(rawBmp, 0f, 0f, paint)
            } else {
                // Sample vibrant accent tint from the legacy icon to tint the liquid glass tile
                val tintColor = if (clearMode) {
                    Color.argb(56, 255, 255, 255)
                } else {
                    sampleAccentGlassTint(rawBmp)
                }
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintColor }
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

                val pad = (size * 0.14f).toInt()
                val fgBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val fgCanvas = Canvas(fgBmp)
                drawable.setBounds(pad, pad, size - pad, size - pad)
                drawable.draw(fgCanvas)

                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = 64
                    colorFilter = android.graphics.PorterDuffColorFilter(
                        Color.BLACK,
                        android.graphics.PorterDuff.Mode.SRC_IN
                    )
                }
                canvas.drawBitmap(fgBmp, 0f, 3f, shadowPaint)

                val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    if (clearMode) {
                        val cm = android.graphics.ColorMatrix().apply { setSaturation(0.25f) }
                        colorFilter = android.graphics.ColorMatrixColorFilter(cm)
                    }
                }
                canvas.drawBitmap(fgBmp, 0f, 0f, fgPaint)
                fgBmp.recycle()
            }
            if (!rawBmp.isRecycled) rawBmp.recycle()
        }

        return bitmap
    }

    private fun sampleAccentGlassTint(bmp: Bitmap): Int {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        val step = 12
        for (y in step until bmp.height step step) {
            for (x in step until bmp.width step step) {
                val px = bmp.getPixel(x, y)
                val a = Color.alpha(px)
                if (a > 160) {
                    val r = Color.red(px)
                    val g = Color.green(px)
                    val b = Color.blue(px)
                    // Skip pure black/white pixels when sampling accent color
                    if (!(r > 238 && g > 238 && b > 238) && !(r < 22 && g < 22 && b < 22)) {
                        rSum += r
                        gSum += g
                        bSum += b
                        count++
                    }
                }
            }
        }
        return if (count > 0) {
            val r = (rSum / count).toInt().coerceIn(40, 235)
            val g = (gSum / count).toInt().coerceIn(40, 235)
            val b = (bSum / count).toInt().coerceIn(40, 235)
            Color.argb(145, r, g, b)
        } else {
            Color.argb(120, 240, 244, 255)
        }
    }

    private fun drawableToRawBitmap(drawable: Drawable, size: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null &&
            drawable.bitmap.width == size && drawable.bitmap.height == size
        ) {
            return drawable.bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(c)
        return bmp
    }

    private fun isCornerOpaque(bmp: Bitmap): Boolean {
        val m = 8
        val points = listOf(
            m to m,
            bmp.width - m to m,
            m to bmp.height - m,
            bmp.width - m to bmp.height - m
        )
        return points.all { (x, y) -> Color.alpha(bmp.getPixel(x, y)) > 235 }
    }

    private fun extractDominantTintOrWhite(bmp: Bitmap): Int {
        // Use crisp off-white glass backing so colorful glyphs pop cleanly
        return Color.rgb(248, 249, 252)
    }

    private fun resolveSafeLabel(raw: CharSequence?, packageName: String): String {
        val trimmed = raw?.toString()?.trim().orEmpty()
        if (trimmed.isNotEmpty()) return trimmed
        val suffix = packageName.substringAfterLast('.').trim()
        return if (suffix.isNotEmpty()) {
            suffix.replaceFirstChar { it.uppercase() }
        } else {
            packageName
        }
    }

    private fun resolveCategory(appInfo: ApplicationInfo, label: String): AppCategory {
        when (appInfo.category) {
            ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
            ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO -> return AppCategory.ENTERTAINMENT
            ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.CREATIVITY
            ApplicationInfo.CATEGORY_NEWS -> return AppCategory.NEWS
            ApplicationInfo.CATEGORY_MAPS,
            ApplicationInfo.CATEGORY_ACCESSIBILITY -> return AppCategory.UTILITIES
        }

        val pkg = appInfo.packageName.lowercase()
        val lbl = label.lowercase()

        return when {
            listOf("game", "play.games", "unity", "roblox", "minecraft", "chess", "puzzle").any {
                pkg.contains(it) || lbl.contains(it)
            } -> AppCategory.GAMES

            listOf("whatsapp", "telegram", "instagram", "facebook", "messenger", "discord", "twitter", "snapchat", "signal", "slack", "dialer", "contacts", "messaging", "mms", "sms", "phone").any {
                pkg.contains(it) || lbl.contains(it)
            } -> AppCategory.SOCIAL

            listOf("docs", "sheets", "slides", "drive", "calendar", "gmail", "mail", "outlook", "notes", "keep", "tasks", "notion", "office", "pdf", "clock", "deskclock").any {
                pkg.contains(it) || lbl.contains(it)
            } -> AppCategory.PRODUCTIVITY

            listOf("youtube", "spotify", "netflix", "music", "video", "twitch", "podcast", "vlc", "player", "radio").any {
                pkg.contains(it) || lbl.contains(it)
            } -> AppCategory.ENTERTAINMENT

            listOf("camera", "photos", "gallery", "snapseed", "lightroom", "draw", "sketch", "studio", "editor").any {
                pkg.contains(it) || lbl.contains(it)
            } -> AppCategory.CREATIVITY

            listOf("shop", "amazon", "ebay", "store", "vending", "market", "food", "uber", "doordash", "wallet", "pay").any {
                pkg.contains(it) || lbl.contains(it)
            } -> AppCategory.SHOPPING

            listOf("news", "reddit", "chrome", "browser", "firefox", "weather", "wikipedia", "reader", "books").any {
                pkg.contains(it) || lbl.contains(it)
            } -> AppCategory.NEWS

            listOf("settings", "calculator", "files", "documentsui", "maps", "compass", "recorder", "terminal", "toolkit", "security").any {
                pkg.contains(it) || lbl.contains(it)
            } -> AppCategory.UTILITIES

            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 -> AppCategory.SYSTEM
            else -> AppCategory.OTHER
        }
    }
}
