<div align="center">

# IN N OUT

**Private, offline-first personal & household finance tracker for Android.**

Track every rupee or dollar coming in and going out—with shake-to-add quick entry, smart notification & bank/UPI SMS capture, receipt scanning, budgets, recurring rules, month-end forecasts, PDF reports, biometric lock, and scheduled backups.

[![Download APK](https://img.shields.io/badge/Download-Latest%20APK%20(Android)-16A34A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/nandakumarjobs9090-png/Expense-tracker/releases/latest/download/IN-N-OUT.apk)
[![Website](https://img.shields.io/badge/Website-in--n--out--tracker.web.app-0A6B43?style=for-the-badge&logo=firebase&logoColor=white)](https://in-n-out-tracker.web.app)
[![Latest Release](https://img.shields.io/github/v/release/nandakumarjobs9090-png/Expense-tracker?style=for-the-badge&color=2563EB&label=Release)](https://github.com/nandakumarjobs9090-png/Expense-tracker/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/nandakumarjobs9090-png/Expense-tracker/android.yml?branch=main&style=for-the-badge&label=Android%20CI&logo=githubactions&logoColor=white)](https://github.com/nandakumarjobs9090-png/Expense-tracker/actions/workflows/android.yml)

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=flat-square&logo=android&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-F59E0B?style=flat-square)

</div>

---

## Download & Install

| Option | Link | Best For |
| :--- | :--- | :--- |
| **Product Website** | [**in-n-out-tracker.web.app**](https://in-n-out-tracker.web.app) | Interactive showcase, calculator & mobile download |
| **Direct APK (One Tap)** | [**Download `IN-N-OUT.apk`**](https://github.com/nandakumarjobs9090-png/Expense-tracker/releases/latest/download/IN-N-OUT.apk) | Installing straight on your Android phone |
| **Auto-Updates via Obtainium** | Add `https://github.com/nandakumarjobs9090-png/Expense-tracker` in [Obtainium](https://github.com/ImranR98/Obtainium) | Automatic release tracking on Android |
| **All Releases & Notes** | [**GitHub Releases**](https://github.com/nandakumarjobs9090-png/Expense-tracker/releases) | Viewing changelog & past versions |
| **CI Build Artifacts** | [**GitHub Actions**](https://github.com/nandakumarjobs9090-png/Expense-tracker/actions/workflows/android.yml) | Downloading raw CI workflow builds |

### Installation Notes (Android)

1. Download **`IN-N-OUT.apk`** on your Android device (Android 8.0 / API 26 or newer) and tap to install.
2. **If Google Play Protect flags the sideload:** because **IN N OUT** includes optional SMS (`RECEIVE_SMS`) and Notification Listener auto-capture, Play Protect's sideload protection may prompt you.
   - Tap **More details → Install anyway**, **or** install from a computer via USB debugging:
     ```bash
     adb install -r IN-N-OUT.apk
     ```
   - On Android 13+, if **Notification Access** shows *"Restricted setting"*, open **Phone Settings → Apps → IN N OUT → ⋮ (top right) → Allow restricted settings**.
3. **Updating from an earlier unsigned debug build:** export a JSON backup in **Settings → Data** first, uninstall the old build, install the new APK, and import your backup. *(Once release keystore secrets are configured in GitHub Actions, updates install seamlessly in place.)*

---

## Screenshots

<div align="center">

| Shake Quick Add (Overlay) | Home & Forecast | Analytics Overview | Transactions & Filters |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/shake-quick-add.png" alt="Shake Quick Add overlay popup over home screen with Undo/Edit, voice/receipt OCR, and quick-amount chips" width="200" /> | <img src="docs/screenshots/home.png" alt="Home screen showing Monthly Cashflow, Month-End Forecast, Savings Goals, and Recent Spending" width="200" /> | <img src="docs/screenshots/analytics.png" alt="Analytics screen with Overview, Trends, Insights, Budget tabs and Daily Spending chart" width="200" /> | <img src="docs/screenshots/transactions.png" alt="Transactions screen with search, sort, type/category filters, and grouped items" width="200" /> |

| Automatic Backup & Lock | Shake & Smart Capture | Categories, Data & Updates |
| :---: | :---: | :---: |
| <img src="docs/screenshots/settings-backup.png" alt="Settings screen showing Automatic Backup schedule, Biometric lock, and Shake to add toggle" width="215" /> | <img src="docs/screenshots/settings-smart.png" alt="Settings screen showing Shake sensitivity, Recurring rules, Evening reminder, and Notification/SMS auto-capture" width="215" /> | <img src="docs/screenshots/settings-about.png" alt="Settings screen showing Category management, JSON Export/Import, and Updates & About" width="215" /> |

</div>

---

## Highlights & Features

### Fast Entry Anywhere
- **Shake to Add Expense:** Shake your phone 3 times (screen on & unlocked) to pop up a translucent quick-entry sheet over any app—without bringing the main app to the front.
- **Quick Settings Tile & Home Widget:** Pull down Quick Settings for **Quick add**, or add the **Glance Home-Screen Widget** with monthly net cashflow, budget progress, and 4 one-tap category shortcut buttons.
- **Quick-Amount & Favourite Chips:** Custom preset amount chips (`₹50`, `₹100`, `₹250`, etc.), long-press category pinning, and a one-tap **Undo / Edit last quick entry** bar.
- **Voice, Receipt OCR & Share Sheet:** Speak an expense, snap/pick a receipt with on-device **ML Kit Text Recognition**, or share payment text/receipts from another app straight into **IN N OUT**.

### Smart Automation & Insights
- **Notification & Bank/UPI SMS Capture (Opt-in):** Parses payment notifications and debit/credit SMS alerts locally on your device (`TransactionTextParser`).
- **Self-Learning Auto-Categoriser:** Learns merchant-to-category rules automatically as you save entries (plus built-in defaults such as `Swiggy → Eating Out`).
- **Monthly & Category Budgets + Alerts:** Track an overall monthly spending cap plus per-category budgets, triggering automatic alerts at **80%** and **100%**.
- **Recurring Rules & Evening Reminders:** Automate rent, salary, and subscriptions (daily, weekly, monthly, or yearly) plus an opt-in evening nudge if nothing was logged today.
- **Savings Goals & Month-End Forecast:** Live month-end spend/savings projection on Home alongside goal progress tracking.
- **Analytics & Reports:** Cashflow breakdown, category charts, 6-month trends, suggested budgets, full **CSV** exports, and formatted monthly **PDF** reports.

### Privacy, Security & Backups
- **100% Local-First Data:** All transactions, budgets, goals, and rules stay on your device in Room/SharedPreferences—no account or cloud lock-in required ([Privacy Policy](https://in-n-out-tracker.web.app/privacy)).
- **Biometric App Lock:** Gate app launch and resume behind fingerprint, face unlock, or device PIN.
- **Scheduled Automatic Backup:** Daily or weekly automatic JSON snapshots saved either to the on-device app backup folder or a chosen external SAF folder (plus one-tap **Save snapshot to Drive / Files**).
- **Git Update Checker:** Built-in check against GitHub Releases and `main` commits alerts you inside **Settings → Updates & About** whenever a newer build ships.

---

## Permissions & Privacy

| Permission / Service | Why It Is Requested | Required? |
| :--- | :--- | :--- |
| `INTERNET` | Check GitHub Releases / `main` commits for app updates | Optional (only on update check) |
| `POST_NOTIFICATIONS` | Budget alerts, daily reminders, recurring logs, and Shake status notification | Optional |
| `SYSTEM_ALERT_WINDOW` | Show the Quick Add overlay popup over other apps on Shake | Only for Shake Quick Add |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Listen to accelerometer only while screen is on & unlocked | Only for Shake Quick Add |
| `RECEIVE_BOOT_COMPLETED` | Restore Shake listener after device reboot if enabled | Only for Shake Quick Add |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prevent OS from killing the Shake background listener | Only for Shake Quick Add |
| `RECEIVE_SMS` / `NotificationListenerService` | Opt-in local parsing of bank/UPI alerts & payment notifications | Off by default |

---

## Tech Stack & Build

- **Language & UI:** Kotlin 2.0, Jetpack Compose (Material 3), Material Icons Extended
- **Persistence & Background:** Room (KSP), WorkManager, DocumentFile (SAF), Jetpack Glance Widget
- **On-Device Intelligence & Security:** Google ML Kit Text Recognition (`16.0.1`), AndroidX BiometricPrompt
- **Build Requirements:** JDK 17, Android SDK (`compileSdk 35`, `minSdk 26`)

```bash
# Run all unit tests
./gradlew testDebugUnitTest

# Build the debug APK
./gradlew assembleDebug
```

---

## Project Architecture

```text
website/                           Static landing page hosted on Firebase Hosting
firebase.json, .firebaserc         Firebase Hosting configuration & project binding
docs/screenshots/                  App screenshots showcased in README
app/src/main/java/com/innout/app/
  InNOutApplication.kt             App-wide coroutine scope for background saves
  MainActivity.kt, InNOutApp.kt    Biometric gate, navigation shell, snackbars & updates
  MainViewModel.kt                 Shared state, backups, reports, smart rules & updates
  QuickAddActivity.kt              Translucent popup (chips, undo/edit, voice & receipt scan)
  backup/
    AutoBackupWorker.kt            WorkManager scheduled SAF & local folder JSON backups
  capture/
    PaymentNotificationListener.kt Opt-in notification capture for payment apps
    SmsCaptureReceiver.kt          Opt-in bank/UPI SMS transaction parser
    ShareEntryActivity.kt          Android Share-sheet handler (text & receipt images)
  data/
    Models.kt, CategoryCatalog.kt  Domain models & editable category catalog
    Database.kt, Repository.kt     Room entities/DAOs & single source of truth
    SettingsStore.kt               Preferences, backup schedule, smart rules & lock state
    Analytics.kt, Filters.kt       Cashflow analytics, trends & query filters
    RecurringEngine.kt             Schedule evaluation for recurring transactions
    BudgetAlertEvaluator.kt        80% / 100% category threshold alert checks
    ForecastCalculator.kt          Month-end spending & net savings projection
    Backup.kt                      JSON full-ledger export & import
  notifications/
    NotificationHelper.kt          Channels & alerts (budgets, recurring, reminders, captures)
  reports/
    ReportGenerator.kt             CSV ledger exporter & monthly filters
    PdfReportBuilder.kt            Android PdfDocument monthly report generator
  security/
    BiometricLock.kt               BiometricPrompt / device credential helper
  shake/
    ShakeDetector.kt               Pure-Kotlin 3-shake gesture detector
    ShakeSensitivity.kt            Low / Medium / High gravity-removed thresholds
    ShakeService.kt                specialUse FGS (active only when screen is on & unlocked)
    BootReceiver.kt                Restores ShakeService after reboot when enabled
    QuickAddTileService.kt         Android Quick Settings tile ("Quick add")
  smart/
    AutoCategorizer.kt             Merchant keyword matcher & self-learning rule store
    TransactionTextParser.kt       Parser for SMS, notifications, voice & OCR receipt text
    ReceiptScanner.kt              On-device ML Kit text recognition wrapper
  update/
    UpdateChecker.kt               GitHub Releases & main commit update checker
  widget/
    InNOutWidget.kt                Glance home-screen widget with category quick buttons
  workers/
    DailyReminderWorker.kt         Evening reminder when no entries are logged
    RecurringWorker.kt             Periodic recurring transaction processor
```

---

## Contributing & Support

- Found a bug, want a feature, or want support for a specific bank/UPI SMS template? Open an issue using our [Issue Templates](https://github.com/nandakumarjobs9090-png/Expense-tracker/issues/new/choose).
- Pull requests and parser improvements are welcome—see [CONTRIBUTING.md](CONTRIBUTING.md).
- If **IN N OUT** helps you keep track of your money, consider starring the repository!

## License

Released under the [MIT License](LICENSE).
