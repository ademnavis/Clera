package app.clera.launcher.core.model

/**
 * Interchangeable visual style modes for CLERA.
 * Both styles share the exact same layout and component hierarchy.
 */
enum class VisualStyle {
    SOLID,
    GLASS,
}

/**
 * Theme mode controlling light/dark polarity.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * Alignment options for the home-screen clock cluster.
 */
enum class ClockAlignment {
    START,
    CENTER,
}

/**
 * Configurable home-screen gesture actions for Phase 1.
 */
enum class GestureAction {
    OPEN_APP_DRAWER,
    OPEN_SEARCH,
    EXPAND_NOTIFICATIONS,
    NONE,
}

/**
 * User-configurable launcher preferences persisted via DataStore.
 */
data class LauncherPreferences(
    val visualStyle: VisualStyle = VisualStyle.SOLID,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val clockAlignment: ClockAlignment = ClockAlignment.START,
    val use24HourFormat: Boolean? = null,
    val dockMaxCount: Int = DEFAULT_DOCK_COUNT,
    val dockComponentKeys: List<String> = emptyList(),
    val favoriteComponentKeys: List<String> = emptyList(),
    val hiddenComponentKeys: Set<String> = emptySet(),
    val swipeDownAction: GestureAction = GestureAction.OPEN_SEARCH,
    val doubleTapAction: GestureAction = GestureAction.OPEN_SEARCH,
    val reduceMotion: Boolean = false,
    val defaultHomeBannerDismissed: Boolean = false,
    val hasSeededDock: Boolean = false,
    val glassScrimAlpha: Float = DEFAULT_GLASS_SCRIM_ALPHA,
) {
    companion object {
        const val MIN_DOCK_COUNT = 4
        const val MAX_DOCK_COUNT = 5
        const val DEFAULT_DOCK_COUNT = 4
        const val DEFAULT_GLASS_SCRIM_ALPHA = 0.28f
    }
}

/**
 * Alphabetical section used by the app drawer.
 */
data class AppSection(
    val letter: Char,
    val apps: List<AppInfo>,
)

/**
 * Pure helper utilities for organizing apps and enforcing dock invariants.
 */
object LauncherLayoutRules {
    fun clampDockCount(count: Int): Int =
        count.coerceIn(LauncherPreferences.MIN_DOCK_COUNT, LauncherPreferences.MAX_DOCK_COUNT)

    fun normalizeDockKeys(keys: List<String>, maxCount: Int): List<String> =
        keys.distinct().take(clampDockCount(maxCount))

    fun toggleDockKey(currentKeys: List<String>, targetKey: String, maxCount: Int): List<String> {
        val clamped = clampDockCount(maxCount)
        return if (targetKey in currentKeys) {
            currentKeys.filterNot { it == targetKey }
        } else {
            val trimmed = if (currentKeys.size >= clamped) {
                currentKeys.drop(currentKeys.size - clamped + 1)
            } else {
                currentKeys
            }
            trimmed + targetKey
        }
    }

    fun toggleFavoriteKey(currentKeys: List<String>, targetKey: String): List<String> =
        if (targetKey in currentKeys) {
            currentKeys.filterNot { it == targetKey }
        } else {
            currentKeys + targetKey
        }

    fun groupAlphabetically(apps: List<AppInfo>): List<AppSection> {
        val sorted = apps.sortedWith(
            compareBy<AppInfo> { it.firstLetter == '#' }
                .thenBy { it.firstLetter }
                .thenBy { it.label.lowercase() }
                .thenBy { it.packageName },
        )
        return sorted
            .groupBy { it.firstLetter }
            .map { (letter, group) -> AppSection(letter = letter, apps = group) }
    }
}
