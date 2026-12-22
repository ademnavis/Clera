package app.clera.launcher.core.model

/**
 * Represents a launchable application installed on the device.
 * Pure Kotlin model free of Android framework references so search, sorting,
 * and layout logic can be unit tested on the JVM.
 */
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isSystemApp: Boolean = false,
    val userSerialNumber: Long = 0L,
) {
    /**
     * Stable unique identifier across multi-activity apps and work profiles.
     */
    val componentKey: String
        get() = "$userSerialNumber:$packageName/$activityName"

    val firstLetter: Char
        get() {
            val ch = label.trimStart().firstOrNull() ?: return '#'
            return if (ch.isLetter()) ch.uppercaseChar() else '#'
        }
}

/**
 * Represents a dynamic or pinned Android app shortcut (API 25+ LauncherApps shortcuts).
 */
data class AppShortcutInfo(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String,
    val userSerialNumber: Long = 0L,
)

/**
 * Snapshot of device battery state emitted by the system battery monitor.
 */
data class BatteryState(
    val percentage: Int = 100,
    val isCharging: Boolean = false,
) {
    val isLow: Boolean
        get() = !isCharging && percentage in 0..15
}
