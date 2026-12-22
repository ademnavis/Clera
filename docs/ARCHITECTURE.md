# CLERA Architecture & Platform Notes

## Module Graph

```text
:app
 ├── :feature:home       ──► :core:design, :core:model
 ├── :feature:appdrawer  ──► :core:design, :core:common, :core:model
 ├── :feature:search     ──► :core:design, :core:common, :core:model
 ├── :core:datastore     ──► :core:model
 ├── :core:system        ──► :core:model
 ├── :core:design        ──► :core:model
 ├── :core:common        ──► :core:model
 └── :core:model         (pure Kotlin JVM module)
```

### Key Architectural Decisions
- **Offline-first & private by default:** Zero network permissions, zero analytics, `android:allowBackup="false"`, and local DataStore persistence.
- **Minimal dependencies in Phase 1:** Only Compose, Core KTX, Activity Compose, Lifecycle, DataStore, and Coroutines are included. Room, Navigation Compose, Coil, WorkManager, and ML Kit will be introduced in the phases that actually use them.
- **Lightweight DI container:** `CleraContainer` in `CleraApplication` wires repositories and system helpers explicitly without annotation-processing overhead.
- **Pure Kotlin business logic:** `AppSearchEngine`, `QuickMathEvaluator`, and `LauncherLayoutRules` have zero Android imports and are covered by fast JVM unit tests.
- **Battery-conscious updates:** Clock and battery indicators react to `ACTION_TIME_TICK` and `ACTION_BATTERY_CHANGED` broadcasts instead of polling timers.
- **Smooth large app lists:** `InstalledAppsRepository` decodes app icons off the main thread into a bounded `LruCache`, and `AppDrawerScreen` uses stable `LazyColumn` keys and content types.

## Permissions Rationale

| Permission | Why it is required | Phase |
| --- | --- | --- |
| `QUERY_ALL_PACKAGES` | Required on Android 11+ for a default `HOME` launcher to discover all installed launchable apps. Complemented by explicit `<queries>` intents. | Phase 1 |
| `REQUEST_DELETE_PACKAGES` | Required on Android 9+ to open the system uninstall confirmation dialog for user-installed apps from the app drawer menu. | Phase 1 |
| `EXPAND_STATUS_BAR` | Optional permission supporting the user-selectable "Swipe down -> Notification shade" gesture. | Phase 1 |

CLERA does **not** request internet, location, contacts, storage, SMS, microphone, camera, or notification-listener permissions in Phase 1.

## Known Android Platform Limitations

1. **Expanding the notification shade:** Android restricts non-system apps from calling internal `StatusBarManager.expandNotificationsPanel()` on newer releases and certain OEM skins. CLERA catches failures gracefully without crashing; users can always use Android's edge/status-bar swipe or set swipe-down to CLERA Search.
2. **Dynamic app shortcuts (`LauncherApps.getShortcuts`):** Android only grants shortcut access to the *currently active default HOME launcher*. When CLERA is opened before being set as default, shortcut queries return empty safely instead of throwing `SecurityException`.
3. **Uninstalling system apps:** System apps cannot be uninstalled by third-party launchers; the Uninstall option is omitted for non-updated system apps.
4. **Live wallpaper blur in Glass Mode:** Phase 1 Glass Mode uses translucent tinted surfaces with specular hairline borders over the real live wallpaper (`windowShowWallpaper="true"`). Hardware `RenderEffect` blur only blurs the app's own window hierarchy unless using `windowBlurBehind` (API 31+, disabled on some low-RAM/OEM devices) — planned for Phase 2 with proper capability detection.
5. **Cross-app overlays (Phase 3 CLERA Pill):** Ordinary launchers cannot draw unrestricted overlays over other apps without explicit user-granted `SYSTEM_ALERT_WINDOW` consent and foreground-service policies.
6. **Screenshot capture (Phase 5):** Requires user-consented `MediaProjection` per Android security model; protected (`FLAG_SECURE`) windows cannot and must not be captured.

## Future Planned Dependencies (Not Yet Added)
- **Phase 2:** `androidx.navigation:navigation-compose`
- **Phase 4:** `androidx.room:room-runtime`, `room-ktx`, `ksp`, `io.coil-kt:coil-compose`, `androidx.work:work-runtime-ktx`, `com.google.mlkit:text-recognition`
