# CLERA — Development Checklist

## Phase 1: Foundation
- [x] Inspect development environment (Java 21, Gradle 8.8, Android SDK 34/35/36, build-tools 35.0.0)
- [x] Establish package name (`app.clera.launcher`) and modular Gradle Kotlin DSL layout
- [x] Register `HOME` + `DEFAULT` + `LAUNCHER` intent filters and `RoleManager.ROLE_HOME` helper
- [x] Build initial CLERA design system (`#111111`, `#F4F4F0`, `#D8D8D2`, `#E53935`, Solid & Glass modes)
- [x] Implement broadcast-driven clock, date, and battery status on Home screen
- [x] Implement `LauncherApps` discovery, live package monitoring, and bounded icon `LruCache`
- [x] Implement app launching, dynamic shortcuts, App Info, Hide/Unhide, and Uninstall intents
- [x] Implement searchable App Drawer with alphabetical grouping & A–Z fast scroller
- [x] Implement Search overlay with ranked search, safe calculator, and quick actions
- [x] Implement basic home gestures (swipe up, swipe down, double tap, long press)
- [x] Persist preferences, dock, favorites, and hidden apps in DataStore
- [x] Add JVM unit tests for search, calculator, and layout rules
- [ ] On-device/emulator QA (blocked in headless CI VM — no emulator/device attached)

## Phase 2: Visual Identity & Home Customisation
- [ ] Multiple home-screen pages (`HorizontalPager`) with drag-and-drop rearrangement
- [ ] Custom clock styles & typography presets
- [ ] Wallpaper picker / Material You wallpaper-derived accent option
- [ ] Controlled background blur (`RenderEffect`) for Glass Mode surfaces on Android 12+
- [ ] Full dedicated Settings screens (Navigation Compose)
- [ ] Grid size, icon size, dock transparency controls

## Phase 3: CLERA Pill
- [ ] Home-screen interactive Dynamic Pill (Idle / Active / Expanded states)
- [ ] Media session integration (requires Notification Listener consent)
- [ ] Charging & battery live pill state
- [ ] Built-in timer & stopwatch
- [ ] Recording / incoming call indicators (where permitted by Android)

## Phase 4: CLERA Space
- [ ] Room database module (`:core:database`)
- [ ] Text notes, screenshots, images, web links, voice notes, text snippets
- [ ] Tags, categories, pinning, reminders (`WorkManager` / `AlarmManager`)
- [ ] Offline OCR via ML Kit Text Recognition & searchable extracted text
- [ ] Share-sheet target (`ACTION_SEND`)

## Phase 5: Advanced Features
- [ ] Screenshot capture (`MediaProjection` with explicit user consent) & editor (crop, draw, blur, OCR)
- [ ] Native Android widget hosting (`AppWidgetHost` / `AppWidgetManager`)
- [ ] Custom CLERA Compose widgets (Weather, Calendar, Battery, Music, Clock)
- [ ] Notification badges / integration (opt-in Notification Listener)
- [ ] Advanced gestures & performance/battery profiling
