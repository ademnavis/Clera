package app.clera.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.clera.launcher.core.design.CleraTheme
import app.clera.launcher.core.model.ThemeMode
import app.clera.launcher.feature.appdrawer.AppActionSheet
import app.clera.launcher.feature.appdrawer.AppDrawerScreen
import app.clera.launcher.feature.appdrawer.HiddenAppsSheet
import app.clera.launcher.feature.home.HomeCustomizeSheet
import app.clera.launcher.feature.home.HomeScreen
import app.clera.launcher.feature.search.SearchOverlayScreen

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory((application as CleraApplication).container)
    }

    private val homeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshDefaultHomeStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val prefs = state.preferences
            val isDark = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            CleraTheme(
                visualStyle = prefs.visualStyle,
                themeMode = prefs.themeMode,
                glassScrimAlpha = prefs.glassScrimAlpha,
            ) {
                CleraLauncherRoot(
                    state = state,
                    viewModel = viewModel,
                    onRequestDefaultHome = {
                        runCatching {
                            homeRoleLauncher.launch(viewModel.createRequestDefaultHomeIntent())
                        }
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDefaultHomeStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing the system Home button while already in CLERA returns cleanly to Home.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.returnToHome()
        }
    }
}

@Composable
private fun CleraLauncherRoot(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    onRequestDefaultHome: () -> Unit,
) {
    val prefs = state.preferences
    val animDuration = if (prefs.reduceMotion) 0 else 220

    // Keep Back on the launcher root from attempting to exit the HOME activity.
    BackHandler(enabled = true) {
        when {
            state.actionSheetApp != null -> viewModel.closeAppActionSheet()
            state.showHiddenAppsSheet -> viewModel.closeHiddenAppsSheet()
            state.showCustomizeSheet -> viewModel.closeCustomizeSheet()
            state.activeOverlay != ActiveOverlay.NONE -> viewModel.closeOverlay()
            else -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(
            epochMillis = state.epochMillis,
            batteryState = state.batteryState,
            preferences = prefs,
            dockApps = state.dockApps,
            favoriteApps = state.favoriteApps,
            isDefaultHome = state.isDefaultHome,
            hiddenAppCount = prefs.hiddenComponentKeys.size,
            loadIcon = viewModel::loadIconBitmap,
            onLaunchApp = viewModel::launchApp,
            onLongPressApp = viewModel::openAppActionSheet,
            onOpenDrawer = viewModel::openDrawer,
            onOpenSearch = viewModel::openSearch,
            onExpandNotifications = viewModel::expandNotificationShade,
            onOpenCustomize = viewModel::openCustomizeSheet,
            onRequestDefaultHome = onRequestDefaultHome,
            onDismissDefaultHomeBanner = viewModel::dismissDefaultHomeBanner,
        )

        AnimatedVisibility(
            visible = state.activeOverlay == ActiveOverlay.APP_DRAWER,
            enter = fadeIn(tween(animDuration)) + slideInVertically(
                animationSpec = tween(animDuration),
                initialOffsetY = { it / 6 },
            ),
            exit = fadeOut(tween(animDuration)) + slideOutVertically(
                animationSpec = tween(animDuration),
                targetOffsetY = { it / 6 },
            ),
        ) {
            AppDrawerScreen(
                allApps = state.allApps,
                favoriteApps = state.favoriteApps,
                hiddenComponentKeys = prefs.hiddenComponentKeys,
                isLoading = state.isLoadingApps,
                loadIcon = viewModel::loadIconBitmap,
                onLaunchApp = viewModel::launchApp,
                onLongPressApp = viewModel::openAppActionSheet,
                onOpenHiddenApps = viewModel::openHiddenAppsSheet,
                onClose = viewModel::closeOverlay,
            )
        }

        AnimatedVisibility(
            visible = state.activeOverlay == ActiveOverlay.SEARCH,
            enter = fadeIn(tween(animDuration)) + slideInVertically(
                animationSpec = tween(animDuration),
                initialOffsetY = { -it / 10 },
            ),
            exit = fadeOut(tween(animDuration)) + slideOutVertically(
                animationSpec = tween(animDuration),
                targetOffsetY = { -it / 10 },
            ),
        ) {
            SearchOverlayScreen(
                allApps = state.allApps,
                hiddenComponentKeys = prefs.hiddenComponentKeys,
                loadIcon = viewModel::loadIconBitmap,
                onLaunchApp = viewModel::launchApp,
                onLongPressApp = viewModel::openAppActionSheet,
                onWebSearch = viewModel::openWebSearch,
                onOpenDeviceSettings = viewModel::openDeviceSettings,
                onOpenCustomize = viewModel::openCustomizeSheet,
                onClose = viewModel::closeOverlay,
            )
        }
    }

    if (state.showCustomizeSheet) {
        HomeCustomizeSheet(
            preferences = prefs,
            isDefaultHome = state.isDefaultHome,
            hiddenAppCount = prefs.hiddenComponentKeys.size,
            onSelectVisualStyle = viewModel::setVisualStyle,
            onSelectThemeMode = viewModel::setThemeMode,
            onSelectClockAlignment = viewModel::setClockAlignment,
            onSelectDockCount = viewModel::setDockMaxCount,
            onSelectSwipeDownAction = viewModel::setSwipeDownAction,
            onSelectDoubleTapAction = viewModel::setDoubleTapAction,
            onSetGlassScrimAlpha = viewModel::setGlassScrimAlpha,
            onSetReduceMotion = viewModel::setReduceMotion,
            onManageHiddenApps = viewModel::openHiddenAppsSheet,
            onRequestDefaultHome = onRequestDefaultHome,
            onOpenDeviceSettings = viewModel::openDeviceSettings,
            onDismiss = viewModel::closeCustomizeSheet,
        )
    }

    if (state.showHiddenAppsSheet) {
        HiddenAppsSheet(
            hiddenApps = state.hiddenApps,
            loadIcon = viewModel::loadIconBitmap,
            onUnhide = { app -> viewModel.setAppHidden(app, hidden = false) },
            onDismiss = viewModel::closeHiddenAppsSheet,
        )
    }

    val selectedApp = state.actionSheetApp
    if (selectedApp != null) {
        val key = selectedApp.componentKey
        AppActionSheet(
            app = selectedApp,
            shortcuts = state.actionSheetShortcuts,
            isFavorite = key in prefs.favoriteComponentKeys,
            isInDock = key in prefs.dockComponentKeys,
            isHidden = key in prefs.hiddenComponentKeys,
            loadIcon = viewModel::loadIconBitmap,
            onLaunch = { viewModel.launchApp(selectedApp) },
            onLaunchShortcut = viewModel::launchShortcut,
            onToggleFavorite = { viewModel.toggleFavoriteApp(selectedApp) },
            onToggleDock = { viewModel.toggleDockApp(selectedApp) },
            onToggleHidden = {
                viewModel.setAppHidden(
                    selectedApp,
                    hidden = key !in prefs.hiddenComponentKeys,
                )
            },
            onOpenAppInfo = { viewModel.openAppInfo(selectedApp) },
            onUninstall = { viewModel.requestUninstall(selectedApp) },
            onDismiss = viewModel::closeAppActionSheet,
        )
    }
}
