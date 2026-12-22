# CLERA

Minimalist, offline-first native Android launcher built with Kotlin, Jetpack Compose, and a modular Gradle Kotlin DSL architecture.

> **Current stage:** Phase 1 — Foundation (`0.1.0-phase1`)

## Phase 1 Implemented Features

- **Default HOME launcher registration:** `HOME` + `DEFAULT` + `LAUNCHER` intent filters and Android 12+ `RoleManager.ROLE_HOME` onboarding banner (with `Settings.ACTION_HOME_SETTINGS` fallback).
- **Home screen:** Edge-to-edge layout over the real device wallpaper, broadcast-driven clock & date (`ACTION_TIME_TICK`, zero polling), real battery percentage & charging indicator (`ACTION_BATTERY_CHANGED`), pinned favorites grid, configurable 4–5 slot dock.
- **Visual identity foundation:** Interchangeable **SOLID** (opaque monochrome) and **GLASS** (translucent over live wallpaper) styles, Dark / Light / System polarity, Deep Black (`#111111`), Off-White (`#F4F4F0`), Neutral Grey (`#D8D8D2`), and restrained Signal Red (`#E53935`) accents, plus dot-matrix dividers and CLERA wordmark.
- **Installed app discovery & launching:** Uses `LauncherApps` (multi-user / work profile aware) with `PackageManager` fallback, live package change updates, and a bounded `LruCache` for decoded app icons.
- **Searchable app drawer:** Alphabetical sections, pinned favorites strip, interactive A–Z fast scroller with haptic feedback and floating letter bubble, ranked search, dynamic app shortcuts (when supported/default launcher), pin to Home/Dock, App Info, Hide/Unhide manager, and Uninstall for non-system apps.
- **Integrated search overlay:** Instant ranked app search, safe offline arithmetic calculator (tap result to copy), web search intent, Android settings, and CLERA customization shortcuts.
- **Configurable gestures:** Swipe up (App Drawer), swipe down (Search / Notification Shade / Off), double tap (Search / Drawer / Off), and long press (Home Customization sheet).
- **Offline persistence:** AndroidX DataStore stores visual style, theme, glass scrim opacity, clock alignment, dock slots/apps, favorites, hidden apps, gesture assignments, reduce motion, and banner state.

## Tech Stack

- **Package name:** `app.clera.launcher` (`.debug` suffix for debug builds)
- **SDK:** `minSdk = 31` (Android 12), `compileSdk = 35`, `targetSdk = 35`
- **Build:** Gradle `8.8` (Kotlin DSL + Version Catalog), AGP `8.6.1`, Kotlin `2.0.21`
- **UI:** Jetpack Compose BOM `2024.12.01`, Material 3, edge-to-edge
- **Persistence:** AndroidX DataStore Preferences `1.1.7`
- **Async:** Kotlin Coroutines `1.9.0` & `StateFlow`

## Project Structure

```text
CLERA/
├── app/                     # Entry point, MainActivity (HOME role), LauncherViewModel, manifest, resources
├── core/
│   ├── model/               # Pure Kotlin domain models & layout rules (+ JVM unit tests)
│   ├── common/              # Ranked AppSearchEngine & QuickMathEvaluator (+ JVM unit tests)
│   ├── design/              # CLERA design tokens, Solid/Glass theme, reusable Compose components
│   ├── datastore/           # Offline-first LauncherPreferencesRepository (DataStore)
│   └── system/              # LauncherApps discovery, icon LRU cache, AppLauncher, RoleManager, Battery/Clock flows
├── feature/
│   ├── home/                # HomeScreen & HomeCustomizeSheet
│   ├── appdrawer/           # AppDrawerScreen, AppActionSheet & HiddenAppsSheet
│   └── search/              # SearchOverlayScreen
├── docs/
│   ├── ARCHITECTURE.md      # Module architecture, permissions rationale, Android limits
│   └── CHECKLIST.md         # Phases 1–5 development tracker
└── gradle/libs.versions.toml
```

## Build & Test

```bash
# Run JVM unit tests across modules
./gradlew test

# Build debug APK
./gradlew assembleDebug

# Install onto a connected Android 12+ device or emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for permissions rationale and Android platform constraints, and [docs/CHECKLIST.md](docs/CHECKLIST.md) for the multi-phase roadmap.
