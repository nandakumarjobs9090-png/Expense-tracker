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
| Siri shortcut "Add expense" | Long-press launcher shortcut "Add transaction" |

## Build

1. Install **Android Studio** (Ladybug 2024.2 or newer) with JDK 17.
2. Open this folder (`inpenso-android`). Let Gradle sync; it downloads everything it needs.
3. Run on a device or emulator (Android 8.0 / API 26 or newer), or `./gradlew assembleDebug`.
4. Unit tests: `./gradlew test`.

## Project layout

```
app/src/main/java/com/inpenso/app/
  MainActivity.kt, InpensoApp.kt     activity, navigation shell, snackbars
  MainViewModel.kt                   state for all screens
  data/
    Models.kt, CategoryCatalog.kt    models and the category store (port of CategoryStore.swift)
    Database.kt, Repository.kt       Room entities/DAO, single source of truth
    SettingsStore.kt                 theme, currency, default category, catalog
    Analytics.kt                     port of AnalyticsViewModel (pure Kotlin, unit-tested)
    Filters.kt                       transactions list search/sort/filter (pure Kotlin, unit-tested)
    Backup.kt                        iOS-compatible JSON import/export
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
