package app.clera.launcher.feature.appdrawer

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.clera.launcher.core.common.AppSearchEngine
import app.clera.launcher.core.design.CleraAppIcon
import app.clera.launcher.core.design.CleraChip
import app.clera.launcher.core.design.CleraDotIndicator
import app.clera.launcher.core.design.CleraDotMatrixDivider
import app.clera.launcher.core.design.CleraSearchField
import app.clera.launcher.core.design.CleraSurface
import app.clera.launcher.core.design.CleraTheme
import app.clera.launcher.core.model.AppInfo
import app.clera.launcher.core.model.AppShortcutInfo
import app.clera.launcher.core.model.LauncherLayoutRules
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    allApps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    hiddenComponentKeys: Set<String>,
    isLoading: Boolean,
    loadIcon: suspend (AppInfo, Int) -> Bitmap?,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onOpenHiddenApps: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CleraTheme.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var query by remember { mutableStateOf("") }
    var activeScrubLetter by remember { mutableStateOf<Char?>(null) }

    val filteredApps = remember(allApps, query, hiddenComponentKeys) {
        AppSearchEngine.search(
            apps = allApps,
            rawQuery = query,
            hiddenComponentKeys = hiddenComponentKeys,
            includeHidden = false,
        )
    }

    val sections = remember(filteredApps) {
        LauncherLayoutRules.groupAlphabetically(filteredApps)
    }

    // Build letter -> LazyColumn item index lookup for instant A-Z scrubbing.
    val showFavorites = query.isBlank() && favoriteApps.isNotEmpty()
    val sectionStartIndex = remember(sections, showFavorites) {
        val map = mutableMapOf<Char, Int>()
        var cursor = if (showFavorites) 1 else 0
        for (section in sections) {
            map[section.letter] = cursor
            cursor += 1 + section.apps.size
        }
        map
    }
    val letters = remember(sections) { sections.map { it.letter } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.overlayScrim)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Drawer header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "ALL APPS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 2.0.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${filteredApps.size}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.textMuted,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hiddenComponentKeys.isNotEmpty()) {
                        CleraChip(
                            label = "Hidden (${hiddenComponentKeys.size})",
                            onClick = onOpenHiddenApps,
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Close app drawer",
                            tint = colors.textPrimary,
                        )
                    }
                }
            }

            // Search bar
            CleraSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search installed apps…",
                onSearch = {
                    filteredApps.firstOrNull()?.let(onLaunchApp)
                },
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            Spacer(modifier = Modifier.height(10.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                filteredApps.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CleraDotIndicator(color = colors.accent, size = 7.dp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (query.isBlank()) "No launchable apps found" else "No matches for \"$query\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }

                else -> {
                    Row(modifier = Modifier.weight(1f)) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 8.dp,
                                top = 4.dp,
                                bottom = 28.dp,
                            ),
                        ) {
                            if (showFavorites) {
                                item(key = "favorites_strip", contentType = "favorites") {
                                    Column(modifier = Modifier.padding(bottom = 14.dp)) {
                                        Text(
                                            text = "FAVORITES",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 1.6.sp,
                                            ),
                                            color = colors.textMuted,
                                            modifier = Modifier.padding(bottom = 10.dp),
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            items(
                                                items = favoriteApps,
                                                key = { "fav_${it.componentKey}" },
                                            ) { app ->
                                                Column(
                                                    modifier = Modifier
                                                        .width(62.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .combinedClickable(
                                                            onClick = { onLaunchApp(app) },
                                                            onLongClick = {
                                                                haptics.performHapticFeedback(
                                                                    HapticFeedbackType.LongPress,
                                                                )
                                                                onLongPressApp(app)
                                                            },
                                                        )
                                                        .padding(vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    CleraAppIcon(
                                                        app = app,
                                                        loadIcon = loadIcon,
                                                        size = 46.dp,
                                                        cornerRadius = 13.dp,
                                                    )
                                                    Spacer(modifier = Modifier.height(5.dp))
                                                    Text(
                                                        text = app.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            letterSpacing = 0.sp,
                                                            fontSize = 10.sp,
                                                        ),
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                        CleraDotMatrixDivider()
                                    }
                                }
                            }

                            sections.forEach { section ->
                                item(
                                    key = "header_${section.letter}",
                                    contentType = "section_header",
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 14.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = section.letter.toString(),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.2.sp,
                                            ),
                                            color = colors.accent,
                                        )
                                    }
                                }

                                items(
                                    items = section.apps,
                                    key = { it.componentKey },
                                    contentType = { "app_row" },
                                ) { app ->
                                    AppDrawerRow(
                                        app = app,
                                        loadIcon = loadIcon,
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = {
                                            haptics.performHapticFeedback(
                                                HapticFeedbackType.LongPress,
                                            )
                                            onLongPressApp(app)
                                        },
                                    )
                                }
                            }
                        }

                        // Compact interactive A–Z fast scroller
                        if (query.isBlank() && letters.size > 3) {
                            AlphabetFastScroller(
                                letters = letters,
                                activeLetter = activeScrubLetter,
                                onLetterSelected = { letter ->
                                    if (letter != activeScrubLetter) {
                                        activeScrubLetter = letter
                                        haptics.performHapticFeedback(
                                            HapticFeedbackType.TextHandleMove,
                                        )
                                        val index = sectionStartIndex[letter]
                                        if (index != null) {
                                            scope.launch {
                                                listState.scrollToItem(index)
                                            }
                                        }
                                    }
                                },
                                onRelease = { activeScrubLetter = null },
                            )
                        }
                    }
                }
            }
        }

        // Floating scrub indicator bubble
        val bubbleLetter = activeScrubLetter
        if (bubbleLetter != null) {
            CleraSurface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp),
                shape = RoundedCornerShape(22.dp),
                elevated = true,
                borderColor = colors.accent.copy(alpha = 0.6f),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = bubbleLetter.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawerRow(
    app: AppInfo,
    loadIcon: suspend (AppInfo, Int) -> Bitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = CleraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CleraAppIcon(
            app = app,
            loadIcon = loadIcon,
            size = 44.dp,
            cornerRadius = 12.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AlphabetFastScroller(
    letters: List<Char>,
    activeLetter: Char?,
    onLetterSelected: (Char) -> Unit,
    onRelease: () -> Unit,
) {
    val colors = CleraTheme.colors
    var columnHeightPx by remember { mutableStateOf(1) }

    fun letterAt(y: Float): Char {
        val ratio = (y / columnHeightPx.toFloat()).coerceIn(0f, 0.9999f)
        val idx = (ratio * letters.size).toInt().coerceIn(0, letters.lastIndex)
        return letters[idx]
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(26.dp)
            .padding(end = 6.dp, top = 8.dp, bottom = 18.dp)
            .onSizeChanged { columnHeightPx = it.height.coerceAtLeast(1) }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> onLetterSelected(letterAt(offset.y)) },
                    onDragEnd = { onRelease() },
                    onDragCancel = { onRelease() },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        onLetterSelected(letterAt(change.position.y))
                    },
                )
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { letter ->
            val isActive = letter == activeLetter
            Text(
                text = letter.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (isActive) 11.sp else 9.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.sp,
                ),
                color = if (isActive) colors.accent else colors.textMuted,
            )
        }
    }
}

/**
 * Context bottom sheet for long-pressed apps (home favorites, dock, drawer, or search).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionSheet(
    app: AppInfo,
    shortcuts: List<AppShortcutInfo>,
    isFavorite: Boolean,
    isInDock: Boolean,
    isHidden: Boolean,
    loadIcon: suspend (AppInfo, Int) -> Bitmap?,
    onLaunch: () -> Unit,
    onLaunchShortcut: (AppShortcutInfo) -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleDock: () -> Unit,
    onToggleHidden: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CleraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xFF171716) else Color(0xFFF4F4F0),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CleraAppIcon(
                    app = app,
                    loadIcon = loadIcon,
                    size = 48.dp,
                    cornerRadius = 14.dp,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CleraChip(
                    label = "Open",
                    selected = true,
                    onClick = {
                        onDismiss()
                        onLaunch()
                    },
                )
            }

            if (shortcuts.isNotEmpty()) {
                Text(
                    text = "SHORTCUTS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = colors.textMuted,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
                shortcuts.forEach { shortcut ->
                    ActionSheetRow(
                        label = shortcut.shortLabel.ifBlank { shortcut.longLabel },
                        leadingDot = true,
                        onClick = {
                            onDismiss()
                            onLaunchShortcut(shortcut)
                        },
                    )
                }
                CleraDotMatrixDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            ActionSheetRow(
                label = if (isFavorite) "Remove from Home favorites" else "Pin to Home favorites",
                icon = Icons.Rounded.Star,
                onClick = {
                    onToggleFavorite()
                    onDismiss()
                },
            )
            ActionSheetRow(
                label = if (isInDock) "Remove from dock" else "Pin to dock",
                leadingDot = true,
                onClick = {
                    onToggleDock()
                    onDismiss()
                },
            )
            ActionSheetRow(
                label = if (isHidden) "Unhide from app drawer" else "Hide from app drawer",
                icon = Icons.Rounded.Close,
                onClick = {
                    onToggleHidden()
                    onDismiss()
                },
            )
            ActionSheetRow(
                label = "App info",
                icon = Icons.Rounded.Info,
                onClick = {
                    onDismiss()
                    onOpenAppInfo()
                },
            )
            if (!app.isSystemApp) {
                ActionSheetRow(
                    label = "Uninstall",
                    icon = Icons.Rounded.Delete,
                    tint = colors.accent,
                    onClick = {
                        onDismiss()
                        onUninstall()
                    },
                )
            }
        }
    }
}

@Composable
private fun ActionSheetRow(
    label: String,
    icon: ImageVector? = null,
    leadingDot: Boolean = false,
    tint: Color = CleraTheme.colors.textPrimary,
    onClick: () -> Unit,
) {
    val colors = CleraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            leadingDot -> CleraDotIndicator(color = colors.accent, size = 7.dp)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Sheet allowing users to view and unhide hidden apps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenAppsSheet(
    hiddenApps: List<AppInfo>,
    loadIcon: suspend (AppInfo, Int) -> Bitmap?,
    onUnhide: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CleraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xFF171716) else Color(0xFFF4F4F0),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "HIDDEN APPS",
                style = MaterialTheme.typography.headlineSmall.copy(
                    letterSpacing = 1.6.sp,
                    fontSize = 18.sp,
                ),
                color = colors.textPrimary,
            )
            if (hiddenApps.isEmpty()) {
                Text(
                    text = "No hidden apps. Long-press any app to hide it from the drawer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                hiddenApps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CleraAppIcon(
                            app = app,
                            loadIcon = loadIcon,
                            size = 40.dp,
                            cornerRadius = 11.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        CleraChip(
                            label = "Unhide",
                            onClick = { onUnhide(app) },
                        )
                    }
                }
            }
        }
    }
}
