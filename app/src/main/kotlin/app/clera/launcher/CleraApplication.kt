package app.clera.launcher

import android.app.Application
import app.clera.launcher.core.datastore.LauncherPreferencesRepository
import app.clera.launcher.core.system.AppLauncher
import app.clera.launcher.core.system.DefaultHomeRoleHelper
import app.clera.launcher.core.system.InstalledAppsRepository
import app.clera.launcher.core.system.SystemStatusMonitor

/**
 * Lightweight dependency container scoped to the launcher process.
 * Avoids heavy DI frameworks in Phase 1 while keeping clear module boundaries.
 */
class CleraContainer(application: Application) {
    val preferencesRepository = LauncherPreferencesRepository(application)
    val installedAppsRepository = InstalledAppsRepository(application)
    val appLauncher = AppLauncher(application, installedAppsRepository)
    val defaultHomeRoleHelper = DefaultHomeRoleHelper(application)
    val systemStatusMonitor = SystemStatusMonitor(application)
}

class CleraApplication : Application() {
    lateinit var container: CleraContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = CleraContainer(this)
    }
}
