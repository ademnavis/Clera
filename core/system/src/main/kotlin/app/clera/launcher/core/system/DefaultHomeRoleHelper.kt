package app.clera.launcher.core.system

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Checks and requests the Android default HOME application role safely on Android 12+.
 */
class DefaultHomeRoleHelper(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val roleManager = appContext.getSystemService(RoleManager::class.java)

    fun isDefaultHome(): Boolean {
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            if (roleManager.isRoleHeld(RoleManager.ROLE_HOME)) return true
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = appContext.packageManager.resolveActivity(
            homeIntent,
            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
        )
        return resolveInfo?.activityInfo?.packageName == appContext.packageName
    }

    /**
     * Returns an Intent that asks the user to choose CLERA as their default launcher.
     * Prefers [RoleManager.createRequestRoleIntent] when available, falling back to
     * system Home settings.
     */
    fun createRequestDefaultHomeIntent(): Intent {
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            if (!roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openHomeSettings(): Intent =
        Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
