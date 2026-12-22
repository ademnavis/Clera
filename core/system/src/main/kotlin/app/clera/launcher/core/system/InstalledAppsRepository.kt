package app.clera.launcher.core.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import app.clera.launcher.core.model.AppInfo
import app.clera.launcher.core.model.AppShortcutInfo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Discovers installed launchable apps across user profiles using [LauncherApps]
 * (with [PackageManager] fallback) and keeps the list synchronized as packages change.
 *
 * Uses a bounded [LruCache] for decoded icon bitmaps so scrolling hundreds of apps
 * stays fast and memory-conscious.
 */
class InstalledAppsRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val launcherApps: LauncherApps? =
        appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val userManager: UserManager? =
        appContext.getSystemService(Context.USER_SERVICE) as? UserManager

    private val ownPackageName: String = appContext.packageName
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Keep roughly up to 16 MiB of decoded app icons cached.
    private val maxCacheKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L)
        .toInt()
        .coerceIn(4 * 1024, 16 * 1024)

    private val iconCache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int = bitmap.byteCount / 1024
    }

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            evictPackageIcons(packageName)
            refreshAsync()
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            refreshAsync()
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            evictPackageIcons(packageName)
            refreshAsync()
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) {
            packageNames.forEach(::evictPackageIcons)
            refreshAsync()
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) {
            packageNames.forEach(::evictPackageIcons)
            refreshAsync()
        }
    }

    private var callbackRegistered = false

    fun startObserving() {
        if (!callbackRegistered) {
            launcherApps?.registerCallback(packageCallback, Handler(Looper.getMainLooper()))
            callbackRegistered = true
        }
        refreshAsync()
    }

    fun stopObserving() {
        if (callbackRegistered) {
            runCatching { launcherApps?.unregisterCallback(packageCallback) }
            callbackRegistered = false
        }
    }

    fun refreshAsync() {
        scope.launch {
            val discovered = queryLaunchableApps()
            _apps.value = discovered
            _isLoading.value = false
        }
    }

    suspend fun loadIconBitmap(app: AppInfo, targetSizePx: Int = 144): Bitmap? =
        withContext(ioDispatcher) {
            val cacheKey = "${app.componentKey}@$targetSizePx"
            iconCache.get(cacheKey)?.let { return@withContext it }

            val drawable = resolveIconDrawable(app) ?: return@withContext null
            val bitmap = renderDrawableToBitmap(drawable, targetSizePx)
            iconCache.put(cacheKey, bitmap)
            bitmap
        }

    suspend fun getAppShortcuts(app: AppInfo): List<AppShortcutInfo> =
        withContext(ioDispatcher) {
            val la = launcherApps ?: return@withContext emptyList()
            val userHandle = findUserHandle(app.userSerialNumber) ?: return@withContext emptyList()
            runCatching {
                val query = LauncherApps.ShortcutQuery().apply {
                    setPackage(app.packageName)
                    setActivity(ComponentName(app.packageName, app.activityName))
                    setQueryFlags(
                        LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                    )
                }
                la.getShortcuts(query, userHandle).orEmpty()
                    .filter { it.isEnabled }
                    .take(5)
                    .map { info ->
                        AppShortcutInfo(
                            id = info.id,
                            packageName = info.`package`,
                            shortLabel = info.shortLabel?.toString().orEmpty()
                                .ifBlank { info.longLabel?.toString().orEmpty() },
                            longLabel = info.longLabel?.toString().orEmpty(),
                            userSerialNumber = app.userSerialNumber,
                        )
                    }
            }.getOrDefault(emptyList())
        }

    fun findUserHandle(serialNumber: Long): UserHandle? {
        val um = userManager ?: return android.os.Process.myUserHandle()
        return um.getUserForSerialNumber(serialNumber) ?: android.os.Process.myUserHandle()
    }

    /**
     * Picks sensible default dock apps from actually installed packages on first run.
     */
    fun suggestDefaultDockKeys(installed: List<AppInfo>, maxCount: Int): List<String> {
        if (installed.isEmpty()) return emptyList()
        val preferredBuckets = listOf(
            listOf("dialer", "phone", "telecom", "incallui"),
            listOf("messaging", "mms", "messages", "sms"),
            listOf("chrome", "firefox", "browser", "brave", "opera", "edge", "samsung.android.app.sbrowser"),
            listOf("camera", "opencamera"),
            listOf("settings"),
        )

        val picked = mutableListOf<AppInfo>()
        for (keywords in preferredBuckets) {
            if (picked.size >= maxCount) break
            val match = installed.firstOrNull { app ->
                app !in picked && keywords.any { kw ->
                    app.packageName.lowercase().contains(kw) || app.label.lowercase() == kw
                }
            }
            if (match != null) picked += match
        }

        if (picked.size < maxCount) {
            installed
                .asSequence()
                .filter { it !in picked }
                .take(maxCount - picked.size)
                .forEach { picked += it }
        }

        return picked.map { it.componentKey }
    }

    private suspend fun queryLaunchableApps(): List<AppInfo> = withContext(ioDispatcher) {
        val results = mutableListOf<AppInfo>()
        val la = launcherApps
        val profiles = launcherProfiles()

        if (la != null && profiles.isNotEmpty()) {
            for (user in profiles) {
                val serial = userManager?.getSerialNumberForUser(user) ?: 0L
                val activities = runCatching { la.getActivityList(null, user) }
                    .getOrDefault(emptyList())

                for (info in activities) {
                    val pkg = info.applicationInfo.packageName
                    if (pkg == ownPackageName) continue
                    val flags = info.applicationInfo.flags
                    val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                    val label = info.label?.toString()?.trim().orEmpty().ifEmpty { pkg }
                    results += AppInfo(
                        packageName = pkg,
                        activityName = info.name,
                        label = label,
                        isSystemApp = isSystem,
                        userSerialNumber = serial,
                    )
                }
            }
        }

        if (results.isEmpty()) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
            for (ri in resolved) {
                val ai = ri.activityInfo ?: continue
                if (ai.packageName == ownPackageName) continue
                val appFlags = ai.applicationInfo?.flags ?: 0
                val isSystem = (appFlags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appFlags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                val label = ri.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                    .ifEmpty { ai.packageName }
                results += AppInfo(
                    packageName = ai.packageName,
                    activityName = ai.name,
                    label = label,
                    isSystemApp = isSystem,
                    userSerialNumber = 0L,
                )
            }
        }

        results
            .distinctBy { it.componentKey }
            .sortedWith(compareBy({ it.label.lowercase() }, { it.packageName }))
    }

    private fun launcherProfiles(): List<UserHandle> {
        val um = userManager ?: return listOf(android.os.Process.myUserHandle())
        return runCatching { um.userProfiles }
            .getOrDefault(listOf(android.os.Process.myUserHandle()))
    }

    private fun resolveIconDrawable(app: AppInfo): Drawable? {
        val component = ComponentName(app.packageName, app.activityName)
        val userHandle = findUserHandle(app.userSerialNumber)
        val la = launcherApps
        if (la != null && userHandle != null) {
            runCatching {
                la.getActivityList(app.packageName, userHandle)
                    .firstOrNull { it.componentName == component }
                    ?.getBadgedIcon(0)
            }.getOrNull()?.let { return it }
        }
        return runCatching { packageManager.getActivityIcon(component) }
            .getOrElse {
                runCatching { packageManager.getApplicationIcon(app.packageName) }.getOrNull()
            }
    }

    private fun renderDrawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val safeSize = sizePx.coerceIn(48, 256)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, safeSize, safeSize)
        drawable.draw(canvas)
        return bitmap
    }

    private fun evictPackageIcons(packageName: String) {
        val snapshot = iconCache.snapshot()
        snapshot.keys
            .filter { it.contains(":$packageName/") }
            .forEach { iconCache.remove(it) }
    }
}
