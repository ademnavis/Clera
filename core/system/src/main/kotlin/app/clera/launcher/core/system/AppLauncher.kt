package app.clera.launcher.core.system

import android.annotation.SuppressLint
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.provider.Settings
import app.clera.launcher.core.model.AppInfo
import app.clera.launcher.core.model.AppShortcutInfo

/**
 * Handles all Android intents invoked by CLERA: launching apps, shortcuts,
 * app info, uninstall confirmation, device settings, web search, and status-bar shade.
 */
class AppLauncher(
    context: Context,
    private val appsRepository: InstalledAppsRepository,
) {
    private val appContext = context.applicationContext
    private val launcherApps =
        appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps

    fun launchApp(app: AppInfo): Boolean {
        val component = ComponentName(app.packageName, app.activityName)
        val user = appsRepository.findUserHandle(app.userSerialNumber)

        val la = launcherApps
        if (la != null && user != null) {
            val launched = runCatching {
                la.startMainActivity(component, user, null, null)
                true
            }.getOrDefault(false)
            if (launched) return true
        }

        val fallbackIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            this.component = component
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        return startSafely(fallbackIntent) ||
            appContext.packageManager.getLaunchIntentForPackage(app.packageName)
                ?.let { startSafely(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } == true
    }

    fun launchShortcut(shortcut: AppShortcutInfo): Boolean {
        val la = launcherApps ?: return false
        val user = appsRepository.findUserHandle(shortcut.userSerialNumber) ?: return false
        return runCatching {
            la.startShortcut(shortcut.packageName, shortcut.id, null, null, user)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(app: AppInfo): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(intent)
    }

    fun requestUninstall(app: AppInfo): Boolean {
        if (app.isSystemApp) return false
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(intent)
    }

    fun openDeviceSettings(): Boolean =
        startSafely(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    fun openWebSearch(query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return false
        val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, trimmed)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafely(webSearchIntent)) return true

        val encoded = Uri.encode(trimmed)
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://duckduckgo.com/?q=$encoded"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(browserIntent)
    }

    /**
     * Best-effort expansion of the Android notification shade.
     * Note: Android restricts non-system callers on some OS versions/OEM skins;
     * failures are handled silently without crashing.
     */
    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotificationShade(): Boolean {
        return runCatching {
            val statusBarService = appContext.getSystemService("statusbar") ?: return false
            val clazz = Class.forName("android.app.StatusBarManager")
            val method = clazz.getMethod("expandNotificationsPanel")
            method.invoke(statusBarService)
            true
        }.getOrDefault(false)
    }

    private fun startSafely(intent: Intent): Boolean {
        return try {
            appContext.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
