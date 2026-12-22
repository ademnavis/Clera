package app.clera.launcher

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.clera.launcher.core.datastore.LauncherPreferencesRepository
import app.clera.launcher.core.model.AppInfo
import app.clera.launcher.core.model.AppShortcutInfo
import app.clera.launcher.core.model.BatteryState
import app.clera.launcher.core.model.ClockAlignment
import app.clera.launcher.core.model.GestureAction
import app.clera.launcher.core.model.LauncherPreferences
import app.clera.launcher.core.model.ThemeMode
import app.clera.launcher.core.model.VisualStyle
import app.clera.launcher.core.system.AppLauncher
import app.clera.launcher.core.system.DefaultHomeRoleHelper
import app.clera.launcher.core.system.InstalledAppsRepository
import app.clera.launcher.core.system.SystemStatusMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ActiveOverlay {
    NONE,
    APP_DRAWER,
    SEARCH,
}

data class LauncherUiState(
    val epochMillis: Long = System.currentTimeMillis(),
    val batteryState: BatteryState = BatteryState(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val allApps: List<AppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val isDefaultHome: Boolean = false,
    val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
    val showCustomizeSheet: Boolean = false,
    val showHiddenAppsSheet: Boolean = false,
    val actionSheetApp: AppInfo? = null,
    val actionSheetShortcuts: List<AppShortcutInfo> = emptyList(),
) {
    private val appsByKey: Map<String, AppInfo>
        get() = allApps.associateBy { it.componentKey }

    val dockApps: List<AppInfo>
        get() {
            val map = appsByKey
            return preferences.dockComponentKeys
                .filterNot { it in preferences.hiddenComponentKeys }
                .mapNotNull { map[it] }
                .take(preferences.dockMaxCount)
        }

    val favoriteApps: List<AppInfo>
        get() {
            val map = appsByKey
            return preferences.favoriteComponentKeys
                .filterNot { it in preferences.hiddenComponentKeys }
                .mapNotNull { map[it] }
        }

    val hiddenApps: List<AppInfo>
        get() = allApps
            .filter { it.componentKey in preferences.hiddenComponentKeys }
            .sortedBy { it.label.lowercase() }
}

private data class TransientOverlayState(
    val isDefaultHome: Boolean = false,
    val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
    val showCustomizeSheet: Boolean = false,
    val showHiddenAppsSheet: Boolean = false,
    val actionSheetApp: AppInfo? = null,
    val actionSheetShortcuts: List<AppShortcutInfo> = emptyList(),
)

class LauncherViewModel(
    private val preferencesRepository: LauncherPreferencesRepository,
    private val appsRepository: InstalledAppsRepository,
    private val appLauncher: AppLauncher,
    private val defaultHomeRoleHelper: DefaultHomeRoleHelper,
    private val systemStatusMonitor: SystemStatusMonitor,
) : ViewModel() {

    private val _transient = MutableStateFlow(
        TransientOverlayState(isDefaultHome = defaultHomeRoleHelper.isDefaultHome()),
    )

    val uiState: StateFlow<LauncherUiState> = combine(
        systemStatusMonitor.observeClockTicks(),
        systemStatusMonitor.observeBatteryState(),
        preferencesRepository.preferences,
        appsRepository.apps,
        appsRepository.isLoading,
    ) { epochMillis, battery, prefs, apps, isLoading ->
        if (!isLoading && !prefs.hasSeededDock && apps.isNotEmpty()) {
            val defaults = appsRepository.suggestDefaultDockKeys(apps, prefs.dockMaxCount)
            viewModelScope.launch {
                preferencesRepository.seedDockIfNeeded(defaults)
            }
        }
        LauncherUiState(
            epochMillis = epochMillis,
            batteryState = battery,
            preferences = prefs,
            allApps = apps,
            isLoadingApps = isLoading,
        )
    }.combine(_transient) { base, transient ->
        base.copy(
            isDefaultHome = transient.isDefaultHome,
            activeOverlay = transient.activeOverlay,
            showCustomizeSheet = transient.showCustomizeSheet,
            showHiddenAppsSheet = transient.showHiddenAppsSheet,
            actionSheetApp = transient.actionSheetApp,
            actionSheetShortcuts = transient.actionSheetShortcuts,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LauncherUiState(isDefaultHome = defaultHomeRoleHelper.isDefaultHome()),
    )

    val activeOverlay: StateFlow<ActiveOverlay> = MutableStateFlow(ActiveOverlay.NONE).also { flow ->
        viewModelScope.launch {
            _transient.collect { flow.value = it.activeOverlay }
        }
    }.asStateFlow()

    init {
        appsRepository.startObserving()
    }

    override fun onCleared() {
        appsRepository.stopObserving()
        super.onCleared()
    }

    fun refreshDefaultHomeStatus() {
        _transient.value = _transient.value.copy(
            isDefaultHome = defaultHomeRoleHelper.isDefaultHome(),
        )
    }

    fun returnToHome() {
        _transient.value = _transient.value.copy(
            activeOverlay = ActiveOverlay.NONE,
            showCustomizeSheet = false,
            showHiddenAppsSheet = false,
            actionSheetApp = null,
            actionSheetShortcuts = emptyList(),
        )
    }

    fun openDrawer() {
        _transient.value = _transient.value.copy(activeOverlay = ActiveOverlay.APP_DRAWER)
    }

    fun openSearch() {
        _transient.value = _transient.value.copy(activeOverlay = ActiveOverlay.SEARCH)
    }

    fun closeOverlay() {
        _transient.value = _transient.value.copy(activeOverlay = ActiveOverlay.NONE)
    }

    fun openCustomizeSheet() {
        _transient.value = _transient.value.copy(showCustomizeSheet = true)
    }

    fun closeCustomizeSheet() {
        _transient.value = _transient.value.copy(showCustomizeSheet = false)
    }

    fun openHiddenAppsSheet() {
        _transient.value = _transient.value.copy(showHiddenAppsSheet = true)
    }

    fun closeHiddenAppsSheet() {
        _transient.value = _transient.value.copy(showHiddenAppsSheet = false)
    }

    fun openAppActionSheet(app: AppInfo) {
        _transient.value = _transient.value.copy(
            actionSheetApp = app,
            actionSheetShortcuts = emptyList(),
        )
        viewModelScope.launch {
            val shortcuts = appsRepository.getAppShortcuts(app)
            if (_transient.value.actionSheetApp?.componentKey == app.componentKey) {
                _transient.value = _transient.value.copy(actionSheetShortcuts = shortcuts)
            }
        }
    }

    fun closeAppActionSheet() {
        _transient.value = _transient.value.copy(
            actionSheetApp = null,
            actionSheetShortcuts = emptyList(),
        )
    }

    suspend fun loadIconBitmap(app: AppInfo, targetSizePx: Int): Bitmap? =
        appsRepository.loadIconBitmap(app, targetSizePx)

    fun launchApp(app: AppInfo) {
        appLauncher.launchApp(app)
    }

    fun launchShortcut(shortcut: AppShortcutInfo) {
        appLauncher.launchShortcut(shortcut)
    }

    fun openAppInfo(app: AppInfo) {
        appLauncher.openAppInfo(app)
    }

    fun requestUninstall(app: AppInfo) {
        appLauncher.requestUninstall(app)
    }

    fun openWebSearch(query: String) {
        appLauncher.openWebSearch(query)
    }

    fun openDeviceSettings() {
        appLauncher.openDeviceSettings()
    }

    fun expandNotificationShade() {
        appLauncher.expandNotificationShade()
    }

    fun createRequestDefaultHomeIntent() = defaultHomeRoleHelper.createRequestDefaultHomeIntent()

    fun setVisualStyle(style: VisualStyle) {
        viewModelScope.launch { preferencesRepository.setVisualStyle(style) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setClockAlignment(alignment: ClockAlignment) {
        viewModelScope.launch { preferencesRepository.setClockAlignment(alignment) }
    }

    fun setDockMaxCount(count: Int) {
        viewModelScope.launch { preferencesRepository.setDockMaxCount(count) }
    }

    fun setSwipeDownAction(action: GestureAction) {
        viewModelScope.launch { preferencesRepository.setSwipeDownAction(action) }
    }

    fun setDoubleTapAction(action: GestureAction) {
        viewModelScope.launch { preferencesRepository.setDoubleTapAction(action) }
    }

    fun setGlassScrimAlpha(alpha: Float) {
        viewModelScope.launch { preferencesRepository.setGlassScrimAlpha(alpha) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setReduceMotion(enabled) }
    }

    fun toggleFavoriteApp(app: AppInfo) {
        viewModelScope.launch { preferencesRepository.toggleFavoriteApp(app.componentKey) }
    }

    fun toggleDockApp(app: AppInfo) {
        viewModelScope.launch { preferencesRepository.toggleDockApp(app.componentKey) }
    }

    fun setAppHidden(app: AppInfo, hidden: Boolean) {
        viewModelScope.launch { preferencesRepository.setAppHidden(app.componentKey, hidden) }
    }

    fun dismissDefaultHomeBanner() {
        viewModelScope.launch { preferencesRepository.dismissDefaultHomeBanner() }
    }

    class Factory(private val container: CleraContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(
                preferencesRepository = container.preferencesRepository,
                appsRepository = container.installedAppsRepository,
                appLauncher = container.appLauncher,
                defaultHomeRoleHelper = container.defaultHomeRoleHelper,
                systemStatusMonitor = container.systemStatusMonitor,
            ) as T
        }
    }
}
