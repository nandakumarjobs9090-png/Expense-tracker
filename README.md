# IN N OUT

Personal finance, expense, income, and savings tracker for Android.
Built with Kotlin, Jetpack Compose (Material 3), Room, WorkManager, BiometricPrompt, and a Glance home-screen widget. All data stays private on your device.

## Features

- **Income & Expense Tracking:** Notes, dates, custom categories (add, rename, recolour, reorder, hide/restore), search, sort, filters, and swipe-to-delete with undo.
- **Monthly & Per-Category Budgets:** Overall monthly budget plus per-category spending limits with automatic notification alerts at **80%** and **100%**.
- **Recurring Transactions:** Schedule daily, weekly, monthly, or yearly rules (rent, subscriptions, salary) with optional notifications when entries are added automatically.
- **Savings Goals & Month-End Forecast:** Track savings goals with contributions and target dates, plus a live month-end spend/net savings projection on Home.
- **Daily Evening Reminder:** Opt-in reminder at a configurable evening time if no transactions were logged that day.
- **Smart Capture & Auto-Categorisation:**
  - Opt-in **Notification auto-capture** (`NotificationListenerService`) and **Bank/UPI SMS auto-capture** (`RECEIVE_SMS`).
  - Learns merchant-to-category mappings automatically (plus built-in defaults like `"Swiggy"` → Eating Out).
  - **Voice entry** and **Receipt OCR scan** (on-device ML Kit Text Recognition) in Quick Add and the transaction form.
  - **Share-sheet integration:** Share payment text or receipt images from other apps directly into **IN N OUT**.
- **Quick Add Enhancements:** Quick-amount chips, long-press favourite category chips, and one-tap **Undo / Edit** of the last quick entry.
- **Analytics:** Cashflow overview, category breakdown, 6-month trends, spending patterns, and suggested budgets.
- **Quick Add (Shake & Quick Settings Tile):** Shake your phone 3 times while the screen is on and unlocked (or tap the **Quick add** Quick Settings tile) to log an entry over any app without opening the main app.
- **Home-Screen Widget:** Glance widget showing monthly net cashflow, income vs. spent, budget progress, `+ Add`, and one-tap **category shortcut buttons**.
- **Scheduled Automatic Backup:** Pick a local or Google Drive folder via Android's storage picker for daily or weekly automatic JSON backups (plus one-tap manual snapshot).
- **Biometric App Lock:** Protect financial data with fingerprint, face, or device PIN on launch and resume.
- **CSV & Monthly PDF Reports:** Export or share full CSV ledgers and formatted monthly PDF reports.
- **Git Update Reminder:** Checks GitHub Releases and the latest `main` commit against the installed build so new updates prompt inside the app.
- **Home-Screen Widget & Launcher Shortcut:** Glance widget showing monthly net cashflow, income vs. spent, budget progress, and quick add.

## Permissions & Quick Add Setup

Open **Settings → Quick add → Shake to add expense** and follow the guided flow:
1. **Notifications** (`POST_NOTIFICATIONS`) — for the persistent low-importance status notification (`Pause 1 hour` / `Turn off`).
2. **Display over other apps** (`SYSTEM_ALERT_WINDOW`) — so `QuickAddActivity` can appear over other apps.
3. **Battery optimisation exemption** (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) — keeps the shake listener active and allows reboot recovery.

Other permissions declared in `AndroidManifest.xml`: `INTERNET` (GitHub update check), `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, and `RECEIVE_BOOT_COMPLETED`.

## Build

1. Install **Android Studio** (Ladybug 2024.2 or newer) with JDK 17, or use GitHub Actions CI.
2. Debug APK: `./gradlew assembleDebug`
3. Unit tests: `./gradlew testDebugUnitTest`

## Project layout

```
app/src/main/java/com/innout/app/
  InNOutApplication.kt             app-wide coroutine scope for background saves
  MainActivity.kt, InNOutApp.kt    biometric gate, navigation shell, update dialog, snackbars
  QuickAddActivity.kt              translucent overlay popup for quick entry
  MainViewModel.kt                 shared state, backups, reports, update checks
  backup/
    AutoBackupWorker.kt            WorkManager scheduled SAF folder backups
  data/
    Models.kt, CategoryCatalog.kt  domain models & category catalog
    Database.kt, Repository.kt     Room entities/DAO & single source of truth
    SettingsStore.kt               preferences, backup schedule, biometric & shake settings
    Analytics.kt, Filters.kt       pure-Kotlin analytics & transaction query helpers
    Backup.kt                      JSON export / import
  reports/
    ReportGenerator.kt             pure-Kotlin CSV generator & month filter
    PdfReportBuilder.kt            Android PdfDocument monthly report & FileProvider share
  security/
    BiometricLock.kt               BiometricPrompt / device credential helper
  shake/
    ShakeSensitivity.kt            Low / Medium / High gravity-removed thresholds
    ShakeDetector.kt               pure-Kotlin 3-shake gesture detector
    ShakeService.kt                specialUse foreground service (screen-on + unlocked only)
    BootReceiver.kt                restarts ShakeService on BOOT_COMPLETED when enabled
    QuickAddTileService.kt         Quick Settings tile ("Quick add")
  update/
    UpdateChecker.kt               GitHub Releases & main commit update checker
  ui/                              theme, charts, components, and screens
  widget/                          Glance home-screen widget
```

## License

MIT — see [LICENSE](LICENSE).
