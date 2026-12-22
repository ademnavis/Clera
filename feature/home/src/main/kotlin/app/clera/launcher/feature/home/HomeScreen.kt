package app.clera.launcher.feature.home

import android.graphics.Bitmap
import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.clera.launcher.core.design.CleraAppIcon
import app.clera.launcher.core.design.CleraChip
import app.clera.launcher.core.design.CleraDotIndicator
import app.clera.launcher.core.design.CleraDotMatrixDivider
import app.clera.launcher.core.design.CleraSurface
import app.clera.launcher.core.design.CleraTheme
import app.clera.launcher.core.design.CleraWordmark
import app.clera.launcher.core.design.cleraQuietClick
import app.clera.launcher.core.model.AppInfo
import app.clera.launcher.core.model.BatteryState
import app.clera.launcher.core.model.ClockAlignment
import app.clera.launcher.core.model.GestureAction
import app.clera.launcher.core.model.LauncherPreferences
import app.clera.launcher.core.model.ThemeMode
import app.clera.launcher.core.model.VisualStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val SWIPE_THRESHOLD_PX = 96f

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    epochMillis: Long,
    batteryState: BatteryState,
    preferences: LauncherPreferences,
    dockApps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    isDefaultHome: Boolean,
    hiddenAppCount: Int,
    loadIcon: suspend (AppInfo, Int) -> Bitmap?,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onExpandNotifications: () -> Unit,
    onOpenCustomize: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onDismissDefaultHomeBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CleraTheme.colors
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    val is24Hour = preferences.use24HourFormat ?: DateFormat.is24HourFormat(context)
    val timeText = remember(epochMillis, is24Hour) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm"
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochMillis))
    }
    val dateText = remember(epochMillis) {
        SimpleDateFormat("EEE · dd MMM", Locale.getDefault())
            .format(Date(epochMillis))
            .uppercase(Locale.getDefault())
    }
    val periodText = remember(epochMillis, is24Hour) {
        if (is24Hour) "" else SimpleDateFormat("a", Locale.getDefault()).format(Date(epochMillis))
    }

    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    fun handleGestureAction(action: GestureAction) {
        when (action) {
            GestureAction.OPEN_APP_DRAWER -> onOpenDrawer()
            GestureAction.OPEN_SEARCH -> onOpenSearch()
            GestureAction.EXPAND_NOTIFICATIONS -> onExpandNotifications()
            GestureAction.NONE -> Unit
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(preferences.swipeDownAction) {
                detectVerticalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onDragEnd = {
                        if (accumulatedDrag <= -SWIPE_THRESHOLD_PX) {
                            onOpenDrawer()
                        } else if (accumulatedDrag >= SWIPE_THRESHOLD_PX) {
                            handleGestureAction(preferences.swipeDownAction)
                        }
                        accumulatedDrag = 0f
                    },
                    onDragCancel = { accumulatedDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                    },
                )
            }
            .pointerInput(preferences.doubleTapAction) {
                detectTapGestures(
                    onDoubleTap = { handleGestureAction(preferences.doubleTapAction) },
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenCustomize()
                    },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Top status row: CLERA wordmark + real battery pill + quick actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CleraWordmark()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BatteryStatusPill(batteryState = batteryState)

                    CleraSurface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .cleraQuietClick(onOpenSearch),
                        shape = RoundedCornerShape(17.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Open search",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    CleraSurface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .cleraQuietClick(onOpenCustomize),
                        shape = RoundedCornerShape(17.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Customize CLERA",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Optional default launcher banner (only shown until CLERA holds ROLE_HOME or dismissed)
            if (!isDefaultHome && !preferences.defaultHomeBannerDismissed) {
                Spacer(modifier = Modifier.height(16.dp))
                DefaultHomeBanner(
                    onRequestDefaultHome = onRequestDefaultHome,
                    onDismiss = onDismissDefaultHomeBanner,
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Expressive Clock & Date cluster
            val horizontalAlignment = if (preferences.clockAlignment == ClockAlignment.CENTER) {
                Alignment.CenterHorizontally
            } else {
                Alignment.Start
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = horizontalAlignment,
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 76.sp,
                            lineHeight = 76.sp,
                            fontWeight = FontWeight.Light,
                        ),
                        color = colors.textPrimary,
                    )
                    if (periodText.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = periodText,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            modifier = Modifier.padding(bottom = 14.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CleraDotIndicator(
                        color = if (batteryState.isLow || batteryState.isCharging) {
                            colors.accent
                        } else {
                            colors.textMuted
                        },
                        size = 6.dp,
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 1.8.sp,
                        ),
                        color = colors.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            CleraDotMatrixDivider(highlightCenter = true)

            // Flexible open canvas containing pinned Favorite Apps
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                if (favoriteApps.isNotEmpty()) {
                    FavoritesGrid(
                        apps = favoriteApps,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = { app ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPressApp(app)
                        },
                    )
                } else {
                    Text(
                        text = buildString {
                            append("Long-press home to customize")
                            if (hiddenAppCount > 0) {
                                append(" · $hiddenAppCount hidden")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 8.dp),
                    )
                }
            }

            // Dock
            DockBar(
                apps = dockApps,
                maxSlots = preferences.dockMaxCount,
                loadIcon = loadIcon,
                onLaunchApp = onLaunchApp,
                onLongPressApp = { app ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPressApp(app)
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle swipe-up drawer handle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .cleraQuietClick(onOpenDrawer)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Open app drawer",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "APPS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun BatteryStatusPill(batteryState: BatteryState) {
    val colors = CleraTheme.colors
    CleraSurface(shape = RoundedCornerShape(17.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CleraDotIndicator(
                color = when {
                    batteryState.isLow -> colors.accent
                    batteryState.isCharging -> colors.accent
                    else -> colors.textSecondary
                },
                size = 6.dp,
            )
            Text(
                text = if (batteryState.isCharging) {
                    "${batteryState.percentage}% CHG"
                } else {
                    "${batteryState.percentage}%"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
private fun DefaultHomeBanner(
    onRequestDefaultHome: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CleraTheme.colors
    CleraSurface(
        shape = RoundedCornerShape(20.dp),
        borderColor = colors.accent.copy(alpha = 0.45f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CleraDotIndicator(color = colors.accent, size = 7.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .cleraQuietClick(onRequestDefaultHome),
            ) {
                Text(
                    text = "Set CLERA as default launcher",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Tap to assign Home role",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss banner",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritesGrid(
    apps: List<AppInfo>,
    loadIcon: suspend (AppInfo, Int) -> Bitmap?,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
) {
    val colors = CleraTheme.colors
    val rows = remember(apps) { apps.chunked(4) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        rows.forEach { rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowApps.forEach { app ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onLongPressApp(app) },
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CleraAppIcon(
                            app = app,
                            loadIcon = loadIcon,
                            size = 50.dp,
                            cornerRadius = 15.dp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.2.sp,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                repeat(4 - rowApps.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockBar(
    apps: List<AppInfo>,
    maxSlots: Int,
    loadIcon: suspend (AppInfo, Int) -> Bitmap?,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
) {
    val colors = CleraTheme.colors
    CleraSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevated = false,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (apps.isEmpty()) {
                Text(
                    text = "Long-press an app in drawer to pin to dock",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                apps.take(maxSlots).forEach { app ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onLongPressApp(app) },
                            )
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CleraAppIcon(
                            app = app,
                            loadIcon = loadIcon,
                            size = 50.dp,
                            cornerRadius = 15.dp,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Quick customization sheet opened by long-pressing the home canvas or tapping Settings.
 * Allows immediate testing of Solid/Glass modes, themes, clock alignment, dock slots,
 * gestures, hidden app management, and default launcher role.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCustomizeSheet(
    preferences: LauncherPreferences,
    isDefaultHome: Boolean,
    hiddenAppCount: Int,
    onSelectVisualStyle: (VisualStyle) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectClockAlignment: (ClockAlignment) -> Unit,
    onSelectDockCount: (Int) -> Unit,
    onSelectSwipeDownAction: (GestureAction) -> Unit,
    onSelectDoubleTapAction: (GestureAction) -> Unit,
    onSetGlassScrimAlpha: (Float) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onManageHiddenApps: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CleraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) ColorSurfaceSolidDark else ColorSurfaceSolidLight,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CLERA HOME",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        letterSpacing = 1.6.sp,
                        fontSize = 18.sp,
                    ),
                    color = colors.textPrimary,
                )
                CleraChip(
                    label = if (isDefaultHome) "Default" else "Set default",
                    selected = isDefaultHome,
                    leadingDot = true,
                    onClick = onRequestDefaultHome,
                )
            }

            // Visual style
            SheetSection(label = "VISUAL STYLE") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CleraChip(
                        label = "Solid",
                        selected = preferences.visualStyle == VisualStyle.SOLID,
                        onClick = { onSelectVisualStyle(VisualStyle.SOLID) },
                    )
                    CleraChip(
                        label = "Glass",
                        selected = preferences.visualStyle == VisualStyle.GLASS,
                        onClick = { onSelectVisualStyle(VisualStyle.GLASS) },
                    )
                }
            }

            if (preferences.visualStyle == VisualStyle.GLASS) {
                SheetSection(label = "GLASS SCRIM OPACITY") {
                    Slider(
                        value = preferences.glassScrimAlpha,
                        onValueChange = onSetGlassScrimAlpha,
                        valueRange = 0.08f..0.65f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.textPrimary,
                            inactiveTrackColor = colors.border,
                        ),
                    )
                }
            }

            // Theme polarity
            SheetSection(label = "THEME") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CleraChip(
                        label = "Dark",
                        selected = preferences.themeMode == ThemeMode.DARK,
                        onClick = { onSelectThemeMode(ThemeMode.DARK) },
                    )
                    CleraChip(
                        label = "Light",
                        selected = preferences.themeMode == ThemeMode.LIGHT,
                        onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                    )
                    CleraChip(
                        label = "System",
                        selected = preferences.themeMode == ThemeMode.SYSTEM,
                        onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                    )
                }
            }

            // Clock alignment & dock slots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SheetSection(label = "CLOCK", modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CleraChip(
                            label = "Left",
                            selected = preferences.clockAlignment == ClockAlignment.START,
                            onClick = { onSelectClockAlignment(ClockAlignment.START) },
                        )
                        CleraChip(
                            label = "Center",
                            selected = preferences.clockAlignment == ClockAlignment.CENTER,
                            onClick = { onSelectClockAlignment(ClockAlignment.CENTER) },
                        )
                    }
                }
                SheetSection(label = "DOCK SLOTS", modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CleraChip(
                            label = "4",
                            selected = preferences.dockMaxCount == 4,
                            onClick = { onSelectDockCount(4) },
                        )
                        CleraChip(
                            label = "5",
                            selected = preferences.dockMaxCount == 5,
                            onClick = { onSelectDockCount(5) },
                        )
                    }
                }
            }

            // Swipe down gesture
            SheetSection(label = "SWIPE DOWN GESTURE") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CleraChip(
                        label = "Search",
                        selected = preferences.swipeDownAction == GestureAction.OPEN_SEARCH,
                        onClick = { onSelectSwipeDownAction(GestureAction.OPEN_SEARCH) },
                    )
                    CleraChip(
                        label = "Shade",
                        selected = preferences.swipeDownAction == GestureAction.EXPAND_NOTIFICATIONS,
                        onClick = { onSelectSwipeDownAction(GestureAction.EXPAND_NOTIFICATIONS) },
                    )
                    CleraChip(
                        label = "Off",
                        selected = preferences.swipeDownAction == GestureAction.NONE,
                        onClick = { onSelectSwipeDownAction(GestureAction.NONE) },
                    )
                }
            }

            // Double tap gesture
            SheetSection(label = "DOUBLE TAP GESTURE") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CleraChip(
                        label = "Search",
                        selected = preferences.doubleTapAction == GestureAction.OPEN_SEARCH,
                        onClick = { onSelectDoubleTapAction(GestureAction.OPEN_SEARCH) },
                    )
                    CleraChip(
                        label = "Drawer",
                        selected = preferences.doubleTapAction == GestureAction.OPEN_APP_DRAWER,
                        onClick = { onSelectDoubleTapAction(GestureAction.OPEN_APP_DRAWER) },
                    )
                    CleraChip(
                        label = "Off",
                        selected = preferences.doubleTapAction == GestureAction.NONE,
                        onClick = { onSelectDoubleTapAction(GestureAction.NONE) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Reduce motion",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                Switch(
                    checked = preferences.reduceMotion,
                    onCheckedChange = onSetReduceMotion,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                    ),
                )
            }

            CleraDotMatrixDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CleraChip(
                    label = "Hidden ($hiddenAppCount)",
                    onClick = {
                        onDismiss()
                        onManageHiddenApps()
                    },
                    modifier = Modifier.weight(1f),
                )
                CleraChip(
                    label = "Device settings",
                    onClick = {
                        onDismiss()
                        onOpenDeviceSettings()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SheetSection(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = CleraTheme.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
            color = colors.textMuted,
        )
        content()
    }
}

private val ColorSurfaceSolidDark = androidx.compose.ui.graphics.Color(0xFF171716)
private val ColorSurfaceSolidLight = androidx.compose.ui.graphics.Color(0xFFF4F4F0)
