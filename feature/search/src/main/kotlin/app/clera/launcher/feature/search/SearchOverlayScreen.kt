package app.clera.launcher.feature.search

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.clera.launcher.core.common.AppSearchEngine
import app.clera.launcher.core.common.QuickMathEvaluator
import app.clera.launcher.core.design.CleraAppIcon
import app.clera.launcher.core.design.CleraDotIndicator
import app.clera.launcher.core.design.CleraDotMatrixDivider
import app.clera.launcher.core.design.CleraSearchField
import app.clera.launcher.core.design.CleraSurface
import app.clera.launcher.core.design.CleraTheme
import app.clera.launcher.core.model.AppInfo

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchOverlayScreen(
    allApps: List<AppInfo>,
    hiddenComponentKeys: Set<String>,
    loadIcon: suspend (AppInfo, Int) -> Bitmap?,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onWebSearch: (String) -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onOpenCustomize: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CleraTheme.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val matchedApps = remember(allApps, query, hiddenComponentKeys) {
        val visibleResults = AppSearchEngine.search(
            apps = allApps,
            rawQuery = query,
            hiddenComponentKeys = hiddenComponentKeys,
            includeHidden = false,
        )
        if (query.isBlank()) visibleResults.take(8) else visibleResults
    }

    val mathResult = remember(query) { QuickMathEvaluator.evaluate(query) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.overlayScrim)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header + Search input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CleraSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Apps, web, or calculate…",
                    focusRequester = focusRequester,
                    onSearch = {
                        when {
                            matchedApps.isNotEmpty() -> onLaunchApp(matchedApps.first())
                            query.isNotBlank() -> onWebSearch(query)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    keyboardController?.hide()
                    onClose()
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close search",
                        tint = colors.textPrimary,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Live Calculator result card
                if (mathResult != null) {
                    item(key = "math_result") {
                        CleraSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("CLERA calculation", mathResult))
                                    Toast.makeText(context, "Copied $mathResult", Toast.LENGTH_SHORT).show()
                                },
                            shape = RoundedCornerShape(20.dp),
                            elevated = true,
                            borderColor = colors.accent.copy(alpha = 0.5f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = "RESULT · TAP TO COPY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 1.4.sp,
                                        ),
                                        color = colors.accent,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = mathResult,
                                        style = MaterialTheme.typography.displayMedium.copy(
                                            fontSize = 34.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = colors.textPrimary,
                                    )
                                }
                                CleraDotIndicator(color = colors.accent, size = 8.dp)
                            }
                        }
                    }
                }

                // App results header
                item(key = "apps_header") {
                    Text(
                        text = if (query.isBlank()) "QUICK LAUNCH" else "APPLICATIONS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = colors.textMuted,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }

                if (matchedApps.isEmpty()) {
                    item(key = "no_apps") {
                        Text(
                            text = "No installed apps match \"$query\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                } else {
                    items(
                        items = matchedApps,
                        key = { it.componentKey },
                    ) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPressApp(app)
                                    },
                                )
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CleraAppIcon(
                                app = app,
                                loadIcon = loadIcon,
                                size = 42.dp,
                                cornerRadius = 12.dp,
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.2.sp,
                                    ),
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                item(key = "actions_divider") {
                    CleraDotMatrixDivider(modifier = Modifier.padding(vertical = 8.dp))
                }

                // Quick actions
                if (query.isNotBlank()) {
                    item(key = "web_search") {
                        QuickActionRow(
                            title = "Search web for \"$query\"",
                            subtitle = "Opens your default search app or browser",
                            icon = Icons.Rounded.Search,
                            onClick = { onWebSearch(query) },
                        )
                    }
                }

                item(key = "customize_clera") {
                    QuickActionRow(
                        title = "CLERA appearance & gestures",
                        subtitle = "Solid / Glass mode, theme, dock, gestures",
                        icon = Icons.Rounded.Settings,
                        onClick = {
                            onClose()
                            onOpenCustomize()
                        },
                    )
                }

                item(key = "device_settings") {
                    QuickActionRow(
                        title = "Android settings",
                        subtitle = "Open system settings",
                        icon = Icons.Rounded.Settings,
                        onClick = {
                            onClose()
                            onOpenDeviceSettings()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val colors = CleraTheme.colors
    CleraSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
