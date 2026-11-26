package com.innout.app.data

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.innout.app.widget.InNOutWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Single source of truth for transactions, budgets and settings. Also keeps the home-screen widget fresh. */
class InNOutRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val dao = InNOutDatabase.get(appContext).dao()

    val settings = SettingsStore(appContext)

    val transactions: Flow<List<Transaction>> =
        dao.observeTransactions().map { rows -> rows.map { it.toDomain() } }

    val budgets: Flow<Map<String, Double>> =
        dao.observeBudgets().map { rows -> rows.associate { it.monthKey to it.amount } }

    suspend fun save(transaction: Transaction) {
        dao.upsertTransaction(transaction.toEntity())
        refreshWidget()
    }

    suspend fun delete(ids: List<String>) {
        dao.deleteTransactions(ids)
        refreshWidget()
    }

    /** Re-inserts transactions removed by a swipe-to-delete that the user undid. */
    suspend fun restore(transactions: List<Transaction>) {
        dao.upsertTransactions(transactions.map { it.toEntity() })
        refreshWidget()
    }

    /** An amount of zero or less removes the budget for that month. */
    suspend fun setBudget(month: Int, year: Int, amount: Double) {
        val key = AnalyticsCalculator.budgetKey(month, year)
        if (amount > 0) dao.upsertBudget(BudgetEntity(key, amount)) else dao.deleteBudget(key)
        refreshWidget()
    }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        Backup.encode(dao.getTransactions().map { it.toDomain() })
    }

    /** Merges the file into existing data by id (existing rows with the same id are overwritten). */
    suspend fun importJson(text: String): Int = withContext(Dispatchers.IO) {
        val imported = Backup.decode(text)
        dao.upsertTransactions(imported.map { it.toEntity() })
        refreshWidget()
        imported.size
    }

    suspend fun resetAll() {
        dao.clearAll()
        settings.resetCatalogAndSettings()
        refreshWidget()
    }

    suspend fun currentTransactions(): List<Transaction> =
        dao.getTransactions().map { it.toDomain() }

    suspend fun currentBudgets(): Map<String, Double> =
        dao.getBudgets().associate { it.monthKey to it.amount }

    private suspend fun refreshWidget() {
        runCatching { InNOutWidget().updateAll(appContext) }
    }

    companion object {
        @Volatile
        private var instance: InNOutRepository? = null

        fun get(context: Context): InNOutRepository =
            instance ?: synchronized(this) {
                instance ?: InNOutRepository(context).also { instance = it }
            }
    }
}
