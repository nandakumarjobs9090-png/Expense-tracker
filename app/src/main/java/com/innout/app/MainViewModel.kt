package com.innout.app

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.innout.app.backup.BackupScheduler
import com.innout.app.capture.SmsInboxScanner
import com.innout.app.data.AnalyticsCalculator
import com.innout.app.data.AnalyticsState
import com.innout.app.data.AppTheme
import com.innout.app.data.AutoBackupSchedule
import com.innout.app.data.CategoryBudget
import com.innout.app.data.CategoryCatalog
import com.innout.app.data.InNOutRepository
import com.innout.app.data.PaymentMethod
import com.innout.app.data.PendingSmsCapture
import com.innout.app.data.RecurringTransaction
import com.innout.app.data.SavingsGoal
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionFilters
import com.innout.app.reports.PdfReportBuilder
import com.innout.app.reports.ReportGenerator
import com.innout.app.shake.ShakeSensitivity
import com.innout.app.update.AppUpdater
import com.innout.app.update.InstallUpdateState
import com.innout.app.update.UpdateChecker
import com.innout.app.update.UpdateInfo
import com.innout.app.util.Money
import com.innout.app.workers.DailyReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

/** A snackbar request. If [actionLabel] is set and tapped, [onAction] runs. */
data class UiMessage(val text: String, val actionLabel: String? = null, val onAction: (() -> Unit)? = null)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = InNOutRepository.get(application)
    private val settings = repository.settings

    val transactions: StateFlow<List<Transaction>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val budgets: StateFlow<Map<String, Double>> = repository.budgets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val categoryBudgets: StateFlow<List<CategoryBudget>> = repository.categoryBudgets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recurringTransactions: StateFlow<List<RecurringTransaction>> = repository.recurringTransactions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val savingsGoals: StateFlow<List<SavingsGoal>> = repository.savingsGoals
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dailyReminderEnabled: StateFlow<Boolean> = settings.dailyReminderEnabled
    val dailyReminderHour: StateFlow<Int> = settings.dailyReminderHour
    val dailyReminderMinute: StateFlow<Int> = settings.dailyReminderMinute
    val learnedCategoryRules: StateFlow<Map<String, String>> = settings.learnedCategoryRules
    val learnedPaymentMethodRules: StateFlow<Map<String, String>> = settings.learnedPaymentMethodRules
    val pendingSmsCaptures: StateFlow<List<PendingSmsCapture>> = settings.pendingSmsCaptures
    val favouriteCategoryIds: StateFlow<List<String>> = settings.favouriteCategoryIds
    val quickAmounts: StateFlow<List<Double>> = settings.quickAmounts
    val autoCaptureNotificationsEnabled: StateFlow<Boolean> = settings.autoCaptureNotificationsEnabled
    val autoCaptureSmsEnabled: StateFlow<Boolean> = settings.autoCaptureSmsEnabled
    val showCardBreakdownOnHome: StateFlow<Boolean> = settings.showCardBreakdownOnHome
    val promptUnknownCardFromSms: StateFlow<Boolean> = settings.promptUnknownCardFromSms
    val defaultPaymentMethod: StateFlow<PaymentMethod> = settings.defaultPaymentMethod
    val updateSourceUrl: StateFlow<String> = settings.updateSourceUrl

    val catalog: StateFlow<CategoryCatalog> = settings.catalog
    val currency: StateFlow<String> = settings.currency
    val theme: StateFlow<AppTheme> = settings.theme
    val defaultCategoryId: StateFlow<String> = settings.defaultCategoryId
    val shakeEnabled: StateFlow<Boolean> = settings.shakeEnabled
    val shakeSensitivity: StateFlow<ShakeSensitivity> = settings.shakeSensitivity
    val biometricLockEnabled: StateFlow<Boolean> = settings.biometricLockEnabled
    val maskWidgetAmounts: StateFlow<Boolean> = settings.maskWidgetAmounts
    val maskAppAmounts: StateFlow<Boolean> = settings.maskAppAmounts
    val cardNicknames: StateFlow<Map<String, String>> = settings.cardNicknames
    val autoBackupTreeUri: StateFlow<String?> = settings.autoBackupTreeUri
    val autoBackupSchedule: StateFlow<AutoBackupSchedule> = settings.autoBackupSchedule
    val lastAutoBackupMillis: StateFlow<Long> = settings.lastAutoBackupMillis
    val lastAutoBackupStatus: StateFlow<String?> = settings.lastAutoBackupStatus

    var suppressLockOnce: Boolean = false

    private val _updateInfo = MutableStateFlow<UpdateInfo?>(null)
    val updateInfo: StateFlow<UpdateInfo?> = _updateInfo.asStateFlow()

    private val _updateInstallState = MutableStateFlow<InstallUpdateState>(InstallUpdateState.Idle)
    val updateInstallState: StateFlow<InstallUpdateState> = _updateInstallState.asStateFlow()

    init {
        checkForUpdates(manual = false)
    }

    /** Month shown on the Analytics tab. */
    private val _analyticsMonth = MutableStateFlow(YearMonth.now())
    val analyticsMonth: StateFlow<YearMonth> = _analyticsMonth.asStateFlow()

    val analytics: StateFlow<AnalyticsState> = analyticsFor(_analyticsMonth)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyAnalytics(YearMonth.now()))

    /** Current-month analytics for the Home tab. */
    val homeAnalytics: StateFlow<AnalyticsState> = analyticsFor(MutableStateFlow(YearMonth.now()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyAnalytics(YearMonth.now()))

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    /** One-shot messages for the snackbar host. */
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    fun notify(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _messages.tryEmit(UiMessage(message, actionLabel, onAction))
    }

    /** Transactions-tab filter/sort state; lives here so it survives tab switches and rotation. */
    private val _filters = MutableStateFlow(TransactionFilters())
    val filters: StateFlow<TransactionFilters> = _filters.asStateFlow()

    fun updateFilters(transform: (TransactionFilters) -> TransactionFilters) {
        _filters.value = transform(_filters.value)
    }

    /** Deletes one transaction and offers an Undo in the snackbar. */
    fun deleteWithUndo(transaction: Transaction) {
        deleteTransactions(listOf(transaction))
        notify("Transaction deleted", "Undo") { restoreTransactions(listOf(transaction)) }
    }

    private fun analyticsFor(month: StateFlow<YearMonth>) =
        combine(transactions, budgets, month, currency, catalog) { list, budgetMap, ym, currencyCode, cat ->
            AnalyticsCalculator.compute(
                transactions = list,
                month = ym.monthValue,
                year = ym.year,
                budgets = budgetMap,
                today = LocalDate.now(),
                categoryName = { id -> cat.category(id).displayName },
                formatMoney = { amount -> Money.format(amount, currencyCode) },
            )
        }

    private fun emptyAnalytics(ym: YearMonth) = AnalyticsCalculator.compute(
        transactions = emptyList(),
        month = ym.monthValue,
        year = ym.year,
        budgets = emptyMap(),
        today = LocalDate.now(),
        categoryName = { it },
        formatMoney = { it.toString() },
    )

    fun setAnalyticsMonth(month: YearMonth) {
        _analyticsMonth.value = month
    }

    // ---- transactions ----

    fun transaction(id: String): Transaction? = transactions.value.firstOrNull { it.id == id }

    fun saveTransaction(transaction: Transaction) {
        viewModelScope.launch { repository.save(transaction) }
    }

    fun deleteTransactions(list: List<Transaction>) {
        viewModelScope.launch { repository.delete(list.map { it.id }) }
    }

    fun restoreTransactions(list: List<Transaction>) {
        viewModelScope.launch { repository.restore(list) }
    }

    // ---- budgets ----

    fun saveBudget(month: Int, year: Int, amount: Double) {
        viewModelScope.launch { repository.setBudget(month, year, amount) }
    }

    fun saveCategoryBudget(month: Int, year: Int, categoryId: String, amount: Double) {
        viewModelScope.launch { repository.setCategoryBudget(month, year, categoryId, amount) }
    }

    // ---- recurring ----

    fun saveRecurring(rule: RecurringTransaction) {
        viewModelScope.launch { repository.saveRecurring(rule) }
    }

    fun deleteRecurring(id: String) {
        viewModelScope.launch { repository.deleteRecurring(id) }
    }

    // ---- savings goals ----

    fun saveSavingsGoal(goal: SavingsGoal) {
        viewModelScope.launch { repository.saveSavingsGoal(goal) }
    }

    fun contributeToGoal(goalId: String, amountDelta: Double) {
        viewModelScope.launch { repository.contributeToGoal(goalId, amountDelta) }
    }

    fun deleteSavingsGoal(id: String) {
        viewModelScope.launch { repository.deleteSavingsGoal(id) }
    }

    // ---- reminders ----

    fun setDailyReminder(enabled: Boolean, hour: Int = settings.dailyReminderHour.value, minute: Int = settings.dailyReminderMinute.value) {
        settings.setDailyReminderEnabled(enabled)
        settings.setDailyReminderTime(hour, minute)
        DailyReminderScheduler.sync(getApplication(), enabled, hour, minute)
    }

    // ---- smart capture & quick controls ----

    fun setAutoCaptureNotificationsEnabled(enabled: Boolean) = settings.setAutoCaptureNotificationsEnabled(enabled)
    fun setAutoCaptureSmsEnabled(enabled: Boolean) = settings.setAutoCaptureSmsEnabled(enabled)
    fun setShowCardBreakdownOnHome(show: Boolean) = settings.setShowCardBreakdownOnHome(show)
    fun setPromptUnknownCardFromSms(enabled: Boolean) = settings.setPromptUnknownCardFromSms(enabled)
    fun setQuickAmounts(amounts: List<Double>) = settings.setQuickAmounts(amounts)
    fun removeLearnedRule(keyword: String) =
        settings.setLearnedCategoryRules(settings.learnedCategoryRules.value - keyword)
    fun clearLearnedRules() = settings.setLearnedCategoryRules(emptyMap())
    fun removeLearnedPaymentRule(ruleKey: String) =
        settings.setLearnedPaymentMethodRules(settings.learnedPaymentMethodRules.value - ruleKey)
    fun clearLearnedPaymentRules() = settings.setLearnedPaymentMethodRules(emptyMap())
    fun dismissPendingSmsCapture(id: String) = settings.removePendingSmsCapture(id)

    // ---- settings ----

    fun setCurrency(code: String) {
        settings.setCurrency(code)
        viewModelScope.launch { repository.refreshWidget() }
    }
    fun setTheme(theme: AppTheme) = settings.setTheme(theme)
    fun setDefaultCategory(id: String) = settings.setDefaultCategoryId(id)
    fun setDefaultPaymentMethod(method: PaymentMethod) = settings.setDefaultPaymentMethod(method)
    fun setUpdateSourceUrl(source: String) = settings.setUpdateSourceUrl(source)
    fun setShakeEnabled(enabled: Boolean) = settings.setShakeEnabled(enabled)
    fun setShakeSensitivity(sensitivity: ShakeSensitivity) = settings.setShakeSensitivity(sensitivity)
    fun setBiometricLockEnabled(enabled: Boolean) = settings.setBiometricLockEnabled(enabled)
    fun setMaskWidgetAmounts(masked: Boolean) {
        settings.setMaskWidgetAmounts(masked)
        viewModelScope.launch { repository.refreshWidget() }
    }
    fun setMaskAppAmounts(masked: Boolean) = settings.setMaskAppAmounts(masked)
    fun setCardNickname(cardLast4: String, nickname: String?) = settings.setCardNickname(cardLast4, nickname)

    fun setAutoBackupFolder(uri: Uri) {
        settings.setAutoBackupTreeUri(uri.toString())
        val nextSchedule = if (settings.autoBackupSchedule.value == AutoBackupSchedule.OFF) {
            AutoBackupSchedule.DAILY
        } else {
            settings.autoBackupSchedule.value
        }
        settings.setAutoBackupSchedule(nextSchedule)
        BackupScheduler.syncSchedule(getApplication(), nextSchedule)
        runAutoBackupNow()
    }

    fun clearAutoBackupFolder() {
        settings.setAutoBackupTreeUri(null)
        viewModelScope.launch {
            _messages.emit(UiMessage("Using on-device app backups folder."))
        }
    }

    fun setAutoBackupSchedule(schedule: AutoBackupSchedule) {
        settings.setAutoBackupSchedule(schedule)
        BackupScheduler.syncSchedule(getApplication(), schedule)
        if (schedule != AutoBackupSchedule.OFF && settings.lastAutoBackupMillis.value == 0L) {
            runAutoBackupNow()
        } else {
            viewModelScope.launch {
                val msg = if (schedule == AutoBackupSchedule.OFF) {
                    "Automatic backup turned off."
                } else {
                    "Automatic backup set to ${schedule.displayName}."
                }
                _messages.emit(UiMessage(msg))
            }
        }
    }

    fun runAutoBackupNow() {
        viewModelScope.launch {
            BackupScheduler.performBackup(getApplication()).fold(
                onSuccess = { msg -> _messages.emit(UiMessage("Auto-backup complete: $msg")) },
                onFailure = { err -> _messages.emit(UiMessage("Auto-backup failed: ${err.message ?: "error"}")) },
            )
        }
    }

    // ---- updates ----

    fun checkForUpdates(manual: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!manual && now - settings.lastUpdateCheckMillis.value < 12 * 3_600_000L) return
        viewModelScope.launch {
            val info = UpdateChecker.checkForUpdate(source = settings.updateSourceUrl.value)
            settings.setLastUpdateCheckMillis(System.currentTimeMillis())
            if (info != null && (manual || info.identifier != settings.dismissedUpdateId.value)) {
                _updateInstallState.value = InstallUpdateState.Idle
                _updateInfo.value = info
            } else if (manual) {
                _messages.emit(UiMessage("You're up to date."))
            }
        }
    }

    fun installAvailableUpdate(context: Context, info: UpdateInfo) {
        val apk = info.apkUrl
        if (apk.isNullOrBlank()) {
            suppressLockOnce = true
            runCatching {
                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(info.url)))
            }
            dismissUpdate()
            return
        }
        viewModelScope.launch {
            _updateInstallState.value = InstallUpdateState.Downloading(null)
            val resultState = AppUpdater.downloadAndInstall(context, apk) { progress ->
                _updateInstallState.value = InstallUpdateState.Downloading(progress)
            }
            _updateInstallState.value = resultState
            if (resultState is InstallUpdateState.InstallerLaunched) {
                suppressLockOnce = true
                _updateInfo.value = null
            }
        }
    }

    fun resetUpdateInstallState() {
        _updateInstallState.value = InstallUpdateState.Idle
    }

    fun dismissUpdate() {
        _updateInfo.value?.let { settings.setDismissedUpdateId(it.identifier) }
        _updateInfo.value = null
        _updateInstallState.value = InstallUpdateState.Idle
    }

    fun scanRecentSmsInbox(context: Context) {
        viewModelScope.launch {
            val res = runCatching { SmsInboxScanner.scanRecent(context, repository) }.getOrNull()
            if (res == null) {
                _messages.emit(UiMessage("Couldn't read SMS inbox."))
            } else if (res.importedCount == 0 && res.queuedForReviewCount == 0) {
                _messages.emit(UiMessage("No new bank/card transactions found in recent SMS."))
            } else {
                val msg = buildString {
                    if (res.importedCount > 0) append("Imported ${res.importedCount} SMS transaction${if (res.importedCount == 1) "" else "s"}")
                    if (res.importedCount > 0 && res.queuedForReviewCount > 0) append(" · ")
                    if (res.queuedForReviewCount > 0) append("${res.queuedForReviewCount} queued for card review")
                }
                _messages.emit(UiMessage(msg))
            }
        }
    }

    // ---- reports ----

    fun exportCsvTo(uri: Uri) {
        viewModelScope.launch {
            val message = runCatching {
                val csv = ReportGenerator.buildCsv(
                    repository.currentTransactions(),
                    settings.catalog.value,
                    settings.currency.value,
                )
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?.bufferedWriter()?.use { it.write(csv) }
                        ?: error("Couldn't open the file for writing.")
                }
            }.fold(
                onSuccess = { "CSV report exported." },
                onFailure = { "CSV export failed: ${it.message ?: "unknown error"}" },
            )
            _messages.emit(UiMessage(message))
        }
    }

    fun shareCsv(context: Context) {
        viewModelScope.launch {
            val result = runCatching {
                val csv = ReportGenerator.buildCsv(
                    repository.currentTransactions(),
                    settings.catalog.value,
                    settings.currency.value,
                )
                withContext(Dispatchers.IO) {
                    suppressLockOnce = true
                    PdfReportBuilder.shareReport(context, "IN-N-OUT-Transactions.csv", "text/csv") { out ->
                        out.bufferedWriter().use { it.write(csv) }
                    }
                }
            }
            result.onFailure {
                _messages.emit(UiMessage("Couldn't share CSV: ${it.message ?: "unknown error"}"))
            }
        }
    }

    fun exportMonthlyPdfTo(uri: Uri, month: YearMonth) {
        viewModelScope.launch {
            val message = runCatching {
                val txs = repository.currentTransactions()
                val budgetMap = repository.currentBudgets()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "w")
                        ?.use { out ->
                            PdfReportBuilder.writeMonthlyPdf(
                                out,
                                month,
                                txs,
                                budgetMap,
                                settings.catalog.value,
                                settings.currency.value,
                            )
                        } ?: error("Couldn't open the file for writing.")
                }
            }.fold(
                onSuccess = { "Monthly PDF report saved." },
                onFailure = { "PDF export failed: ${it.message ?: "unknown error"}" },
            )
            _messages.emit(UiMessage(message))
        }
    }

    fun shareMonthlyPdf(context: Context, month: YearMonth) {
        viewModelScope.launch {
            val result = runCatching {
                val txs = repository.currentTransactions()
                val budgetMap = repository.currentBudgets()
                val fileName = "IN-N-OUT-${month}.pdf"
                withContext(Dispatchers.IO) {
                    suppressLockOnce = true
                    PdfReportBuilder.shareReport(context, fileName, "application/pdf") { out ->
                        PdfReportBuilder.writeMonthlyPdf(
                            out,
                            month,
                            txs,
                            budgetMap,
                            settings.catalog.value,
                            settings.currency.value,
                        )
                    }
                }
            }
            result.onFailure {
                _messages.emit(UiMessage("Couldn't share PDF: ${it.message ?: "unknown error"}"))
            }
        }
    }
    fun updateCatalog(transform: (CategoryCatalog) -> com.innout.app.data.CategoryCatalogState) {
        settings.updateCatalog(transform(settings.catalog.value))
        viewModelScope.launch { repository.refreshWidget() }
    }

    // ---- backup ----

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            val message = runCatching {
                val text = repository.exportJson()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?.bufferedWriter()?.use { it.write(text) }
                        ?: error("Couldn't open the file for writing.")
                }
            }.fold(
                onSuccess = { "Your data has been exported successfully." },
                onFailure = { "Export failed: ${it.message ?: "unknown error"}" },
            )
            _messages.emit(UiMessage(message))
        }
    }

    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            val message = runCatching {
                val text = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.use { it.readText() }
                        ?: error("Couldn't open the file.")
                }
                repository.importJson(text)
            }.fold(
                onSuccess = { count -> "Imported $count transaction${if (count == 1) "" else "s"}." },
                onFailure = { "Failed to import data. ${it.message ?: "Please check the file format and try again."}" },
            )
            _messages.emit(UiMessage(message))
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAll()
            _messages.emit(UiMessage("All data has been reset."))
        }
    }
}
