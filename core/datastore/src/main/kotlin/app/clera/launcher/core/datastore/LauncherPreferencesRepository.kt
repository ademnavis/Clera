package app.clera.launcher.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.clera.launcher.core.model.ClockAlignment
import app.clera.launcher.core.model.GestureAction
import app.clera.launcher.core.model.LauncherLayoutRules
import app.clera.launcher.core.model.LauncherPreferences
import app.clera.launcher.core.model.ThemeMode
import app.clera.launcher.core.model.VisualStyle
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.cleraPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "clera_launcher_prefs",
)

/**
 * Local offline-first preferences repository backed by AndroidX DataStore.
 */
class LauncherPreferencesRepository(
    context: Context,
) {
    private val dataStore = context.applicationContext.cleraPreferencesDataStore

    private object Keys {
        val VISUAL_STYLE = stringPreferencesKey("visual_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CLOCK_ALIGNMENT = stringPreferencesKey("clock_alignment")
        val DOCK_MAX_COUNT = intPreferencesKey("dock_max_count")
        val DOCK_KEYS = stringPreferencesKey("dock_component_keys")
        val FAVORITE_KEYS = stringPreferencesKey("favorite_component_keys")
        val HIDDEN_KEYS = stringSetPreferencesKey("hidden_component_keys")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val DEFAULT_HOME_BANNER_DISMISSED = booleanPreferencesKey("default_home_banner_dismissed")
        val HAS_SEEDED_DOCK = booleanPreferencesKey("has_seeded_dock")
        val GLASS_SCRIM_ALPHA = floatPreferencesKey("glass_scrim_alpha")
    }

    val preferences: Flow<LauncherPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val maxDock = LauncherLayoutRules.clampDockCount(
                prefs[Keys.DOCK_MAX_COUNT] ?: LauncherPreferences.DEFAULT_DOCK_COUNT,
            )
            LauncherPreferences(
                visualStyle = prefs[Keys.VISUAL_STYLE].toEnumOrDefault(VisualStyle.SOLID),
                themeMode = prefs[Keys.THEME_MODE].toEnumOrDefault(ThemeMode.DARK),
                clockAlignment = prefs[Keys.CLOCK_ALIGNMENT].toEnumOrDefault(ClockAlignment.START),
                dockMaxCount = maxDock,
                dockComponentKeys = LauncherLayoutRules.normalizeDockKeys(
                    decodeOrderedList(prefs[Keys.DOCK_KEYS]),
                    maxDock,
                ),
                favoriteComponentKeys = decodeOrderedList(prefs[Keys.FAVORITE_KEYS]).distinct(),
                hiddenComponentKeys = prefs[Keys.HIDDEN_KEYS] ?: emptySet(),
                swipeDownAction = prefs[Keys.SWIPE_DOWN_ACTION].toEnumOrDefault(GestureAction.OPEN_SEARCH),
                doubleTapAction = prefs[Keys.DOUBLE_TAP_ACTION].toEnumOrDefault(GestureAction.OPEN_SEARCH),
                reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
                defaultHomeBannerDismissed = prefs[Keys.DEFAULT_HOME_BANNER_DISMISSED] ?: false,
                hasSeededDock = prefs[Keys.HAS_SEEDED_DOCK] ?: false,
                glassScrimAlpha = (prefs[Keys.GLASS_SCRIM_ALPHA]
                    ?: LauncherPreferences.DEFAULT_GLASS_SCRIM_ALPHA).coerceIn(0.05f, 0.70f),
            )
        }

    suspend fun setVisualStyle(style: VisualStyle) {
        dataStore.edit { it[Keys.VISUAL_STYLE] = style.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setClockAlignment(alignment: ClockAlignment) {
        dataStore.edit { it[Keys.CLOCK_ALIGNMENT] = alignment.name }
    }

    suspend fun setDockMaxCount(count: Int) {
        val clamped = LauncherLayoutRules.clampDockCount(count)
        dataStore.edit { prefs ->
            prefs[Keys.DOCK_MAX_COUNT] = clamped
            val currentDock = decodeOrderedList(prefs[Keys.DOCK_KEYS])
            prefs[Keys.DOCK_KEYS] = encodeOrderedList(
                LauncherLayoutRules.normalizeDockKeys(currentDock, clamped),
            )
        }
    }

    suspend fun seedDockIfNeeded(defaultKeys: List<String>) {
        if (defaultKeys.isEmpty()) return
        dataStore.edit { prefs ->
            if (prefs[Keys.HAS_SEEDED_DOCK] == true) return@edit
            val maxDock = LauncherLayoutRules.clampDockCount(
                prefs[Keys.DOCK_MAX_COUNT] ?: LauncherPreferences.DEFAULT_DOCK_COUNT,
            )
            prefs[Keys.DOCK_KEYS] = encodeOrderedList(
                LauncherLayoutRules.normalizeDockKeys(defaultKeys, maxDock),
            )
            prefs[Keys.HAS_SEEDED_DOCK] = true
        }
    }

    suspend fun toggleDockApp(componentKey: String) {
        dataStore.edit { prefs ->
            val maxDock = LauncherLayoutRules.clampDockCount(
                prefs[Keys.DOCK_MAX_COUNT] ?: LauncherPreferences.DEFAULT_DOCK_COUNT,
            )
            val current = decodeOrderedList(prefs[Keys.DOCK_KEYS])
            val updated = LauncherLayoutRules.toggleDockKey(current, componentKey, maxDock)
            prefs[Keys.DOCK_KEYS] = encodeOrderedList(updated)
            prefs[Keys.HAS_SEEDED_DOCK] = true
        }
    }

    suspend fun toggleFavoriteApp(componentKey: String) {
        dataStore.edit { prefs ->
            val current = decodeOrderedList(prefs[Keys.FAVORITE_KEYS])
            val updated = LauncherLayoutRules.toggleFavoriteKey(current, componentKey)
            prefs[Keys.FAVORITE_KEYS] = encodeOrderedList(updated)
        }
    }

    suspend fun setAppHidden(componentKey: String, hidden: Boolean) {
        dataStore.edit { prefs ->
            val currentHidden = prefs[Keys.HIDDEN_KEYS] ?: emptySet()
            prefs[Keys.HIDDEN_KEYS] = if (hidden) {
                currentHidden + componentKey
            } else {
                currentHidden - componentKey
            }
            if (hidden) {
                // Keep hidden apps out of dock and home favorites.
                val dock = decodeOrderedList(prefs[Keys.DOCK_KEYS]).filterNot { it == componentKey }
                val favs = decodeOrderedList(prefs[Keys.FAVORITE_KEYS]).filterNot { it == componentKey }
                prefs[Keys.DOCK_KEYS] = encodeOrderedList(dock)
                prefs[Keys.FAVORITE_KEYS] = encodeOrderedList(favs)
            }
        }
    }

    suspend fun setSwipeDownAction(action: GestureAction) {
        dataStore.edit { it[Keys.SWIPE_DOWN_ACTION] = action.name }
    }

    suspend fun setDoubleTapAction(action: GestureAction) {
        dataStore.edit { it[Keys.DOUBLE_TAP_ACTION] = action.name }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun dismissDefaultHomeBanner() {
        dataStore.edit { it[Keys.DEFAULT_HOME_BANNER_DISMISSED] = true }
    }

    suspend fun setGlassScrimAlpha(alpha: Float) {
        dataStore.edit { it[Keys.GLASS_SCRIM_ALPHA] = alpha.coerceIn(0.05f, 0.70f) }
    }

    private fun encodeOrderedList(keys: List<String>): String =
        keys.filter { it.isNotBlank() }.joinToString(separator = LIST_DELIMITER)

    private fun decodeOrderedList(encoded: String?): List<String> =
        encoded.orEmpty()
            .split(LIST_DELIMITER)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
        if (this == null) return default
        return runCatching { enumValueOf<T>(this) }.getOrDefault(default)
    }

    private companion object {
        const val LIST_DELIMITER = "\n"
    }
}
