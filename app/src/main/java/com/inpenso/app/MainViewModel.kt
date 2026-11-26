package com.inpenso.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.inpenso.app.data.AnalyticsCalculator
import com.inpenso.app.data.AnalyticsState
import com.inpenso.app.data.AppTheme
import com.inpenso.app.data.CategoryCatalog
import com.inpenso.app.data.InpensoRepository
import com.inpenso.app.data.Transaction
import com.inpenso.app.data.TransactionFilters
import com.inpenso.app.shake.ShakeSensitivity
import com.inpenso.app.util.Money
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

    private val repository = InpensoRepository.get(application)
    private val settings = repository.settings

    val transactions: StateFlow<List<Transaction>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val budgets: StateFlow<Map<String, Double>> = repository.budgets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val catalog: StateFlow<CategoryCatalog> = settings.catalog
    val currency: StateFlow<String> = settings.currency
    val theme: StateFlow<AppTheme> = settings.theme
    val defaultCategoryId: StateFlow<String> = settings.defaultCategoryId
    val shakeEnabled: StateFlow<Boolean> = settings.shakeEnabled
    val shakeSensitivity: StateFlow<ShakeSensitivity> = settings.shakeSensitivity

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

    /** Deletes one transaction and offers an Undo in the snackbar (iOS shows the same 3-second undo). */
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

    // ---- settings ----

    fun setCurrency(code: String) = settings.setCurrency(code)
    fun setTheme(theme: AppTheme) = settings.setTheme(theme)
    fun setDefaultCategory(id: String) = settings.setDefaultCategoryId(id)
    fun setShakeEnabled(enabled: Boolean) = settings.setShakeEnabled(enabled)
    fun setShakeSensitivity(sensitivity: ShakeSensitivity) = settings.setShakeSensitivity(sensitivity)
    fun updateCatalog(transform: (CategoryCatalog) -> com.inpenso.app.data.CategoryCatalogState) {
        settings.updateCatalog(transform(settings.catalog.value))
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
