# Inpenso for Android

A native Android port of [VintusS/Inpenso](https://github.com/VintusS/Inpenso), the iOS expense tracker.
Kotlin, Jetpack Compose (Material 3), Room and a Glance home-screen widget. All data stays on the device.

## Features

| iOS app | Android port |
|---|---|
| Income and expense tracking with notes and dates | Same |
| 11 built-in categories + custom categories (add, rename, recolour, reorder, hide/restore) | Same (reorder with up/down buttons instead of drag) |
| Monthly budgets with alerts and budget history | Same |
| Analytics: overview, categories, trends, insights (projection, weekday vs weekend, category changes, suggested budget) | Same logic, ported 1:1 |
| Transactions list: month picker, search, sort, type and category filters, swipe to delete with undo | Same |
| Currency, theme (system/light/dark), default category | Same |
| JSON export / import | Same file format as iOS |
| Home-screen widget | Glance widget: net cashflow, income vs spent, budget bar, "+ Add" button |
| Siri shortcut "Add expense" | Long-press launcher shortcut "Add transaction", Quick Settings tile, and optional shake-to-add popup |

## Quick add (Shake & Quick Settings tile)

Log an expense or income from anywhere without bringing the main app to the front:

- **Shake trigger (off by default):** Shake the phone 3 times while the screen is on and unlocked to open a translucent bottom-sheet popup (`QuickAddActivity`) over the current app. Enter the amount, optionally change the category or date/time, and tap **Save**. The title is auto-filled from the selected category and your last-used category is remembered.
- **Quick Settings tile:** Pull down Quick Settings, edit tiles, and add **Quick add** to open the same popup with one tap.
- **How to enable shake-to-add:** Open **Settings → Quick add → Shake to add expense** and follow the guided flow to grant:
  1. **Notifications** (`POST_NOTIFICATIONS`) — for the persistent low-importance status notification (`Pause 1 hour` / `Turn off`).
  2. **Display over other apps** (`SYSTEM_ALERT_WINDOW`) — so the popup can appear over other apps.
  3. **Battery optimisation exemption** (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) — so the foreground listener stays active and can restart after reboot.
- **Other manifest permissions used by this feature:** `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, and `RECEIVE_BOOT_COMPLETED`.
- **Battery & privacy note:** The accelerometer (`SENSOR_DELAY_UI`) is registered only while the screen is on and unlocked, and unregistered immediately when the screen turns off or locks.

## Build

1. Install **Android Studio** (Ladybug 2024.2 or newer) with JDK 17.
2. Open this folder (`inpenso-android`). Let Gradle sync; it downloads everything it needs.
3. Run on a device or emulator (Android 8.0 / API 26 or newer), or `./gradlew assembleDebug`.
4. Unit tests: `./gradlew testDebugUnitTest`.

## Project layout

```
app/src/main/java/com/inpenso/app/
  InpensoApplication.kt            app-wide coroutine scope for background saves
  MainActivity.kt, InpensoApp.kt     activity, navigation shell, snackbars
  QuickAddActivity.kt                translucent overlay popup for quick entry
  MainViewModel.kt                   state for all screens
  data/
    Models.kt, CategoryCatalog.kt    models and the category store (port of CategoryStore.swift)
    Database.kt, Repository.kt       Room entities/DAO, single source of truth
    SettingsStore.kt                 theme, currency, default/last-used category, shake settings
    Analytics.kt                     port of AnalyticsViewModel (pure Kotlin, unit-tested)
    Filters.kt                       transactions list search/sort/filter (pure Kotlin, unit-tested)
    Backup.kt                        iOS-compatible JSON import/export
  shake/
    ShakeSensitivity.kt              Low / Medium / High gravity-removed thresholds
    ShakeDetector.kt                 pure-Kotlin 3-shake gesture detector (unit-tested)
    ShakeService.kt                  specialUse foreground service (screen-on + unlocked only)
    BootReceiver.kt                  restarts ShakeService on BOOT_COMPLETED when enabled
    QuickAddTileService.kt           Quick Settings tile ("Quick add")
  ui/                                theme, charts, components, and the screens
  widget/                            Glance widget + receiver
```

## Import / export compatibility

Exports are a JSON array of `{ id, title, price, date, category, type, categoryID, notes }`, the same shape the
iOS app writes. Dates are seconds since 2001-01-01 UTC (Swift's default), so a file exported on iOS imports
here and vice versa. Notes:

- Importing **merges by transaction id** and never deletes existing entries. (The iOS app replaces its data.)
- Custom categories are not part of the file. A transaction that uses a custom category exports with
  `category: "others"` for iOS and keeps its real `categoryID`; on a device that doesn't know that id it
  shows as "Others".
- Budgets are not part of the export (same as iOS).

## Verification status — please read

This code was written without access to the Android SDK or Maven/Google repositories, so **the full app has
not been compiled or run**. What was checked:

- The pure-Kotlin logic (`Analytics`, `CategoryCatalog`, `Filters`, `Money`) was compiled with Kotlin 2.0.21 and
  its 28 unit tests pass.
- The Compose / Room / Glance / manifest code was reviewed line by line by a second reviewer for API and
  cross-file mismatches, and the one real bug found (an undo snackbar that never timed out) was fixed.
- Not verified: `Backup.kt` against a real iOS export, the widget on a device, and visual layout.

Expect to fix a few small things on the first sync (a library API that moved, an icon name that was
deprecated). Likeliest spots: icon names in `ui/components/Icons.kt` and version numbers in
`gradle/libs.versions.toml`.

## Differences from iOS

- No Siri/App Intents; the launcher shortcut and widget button cover quick add.
- No drag-to-reorder for categories.
- No iCloud; use export/import to move data.
- Dates are stored as instants and shown in the device time zone.

## License

MIT, same as the original. See `LICENSE`.
