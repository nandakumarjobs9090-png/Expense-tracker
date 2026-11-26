package com.innout.app.data

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.innout.app.notifications.NotificationHelper
import com.innout.app.smart.AutoCategorizer
import com.innout.app.util.Money
import com.innout.app.widget.InNOutWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Single source of truth for transactions, budgets, recurring rules, goals and settings. */
class InNOutRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val dao = InNOutDatabase.get(appContext).dao()
    private val recurringMutex = Mutex()

    val settings = SettingsStore(appContext)

    val transactions: Flow<List<Transaction>> =
        dao.observeTransactions().map { rows -> rows.map { it.toDomain() } }

    val budgets: Flow<Map<String, Double>> =
        dao.observeBudgets().map { rows -> rows.associate { it.monthKey to it.amount } }

    val categoryBudgets: Flow<List<CategoryBudget>> =
        dao.observeCategoryBudgets().map { rows -> rows.map { it.toDomain() } }

    val recurringTransactions: Flow<List<RecurringTransaction>> =
        dao.observeRecurringTransactions().map { rows -> rows.map { it.toDomain() } }

    val savingsGoals: Flow<List<SavingsGoal>> =
        dao.observeSavingsGoals().map { rows -> rows.map { it.toDomain() } }

    suspend fun save(transaction: Transaction) {
        dao.upsertTransaction(transaction.toEntity())
        val updatedRules = AutoCategorizer.learn(
            merchantOrTitle = transaction.title,
            categoryId = transaction.categoryId,
            catalog = settings.catalog.value,
            existingRules = settings.learnedCategoryRules.value,
        )
        if (updatedRules != settings.learnedCategoryRules.value) {
            settings.setLearnedCategoryRules(updatedRules)
        }
        refreshWidget()
        evaluateBudgetAlerts()
    }

    suspend fun transactionById(id: String): Transaction? =
        dao.getTransactions().firstOrNull { it.id == id }?.toDomain()

    suspend fun delete(ids: List<String>) {
        dao.deleteTransactions(ids)
        refreshWidget()
    }

    /** Re-inserts transactions removed by a swipe-to-delete that the user undid. */
    suspend fun restore(transactions: List<Transaction>) {
        dao.upsertTransactions(transactions.map { it.toEntity() })
        refreshWidget()
        evaluateBudgetAlerts()
    }

    /** An amount of zero or less removes the budget for that month. */
    suspend fun setBudget(month: Int, year: Int, amount: Double) {
        val key = AnalyticsCalculator.budgetKey(month, year)
        if (amount > 0) dao.upsertBudget(BudgetEntity(key, amount)) else dao.deleteBudget(key)
        refreshWidget()
        evaluateBudgetAlerts()
    }

    /** An amount of zero or less removes the per-category budget for that month. */
    suspend fun setCategoryBudget(month: Int, year: Int, categoryId: String, amount: Double) {
        val monthKey = AnalyticsCalculator.budgetKey(month, year)
        val id = "$monthKey:$categoryId"
        if (amount > 0) {
            dao.upsertCategoryBudget(CategoryBudgetEntity(id, monthKey, categoryId, amount))
        } else {
            dao.deleteCategoryBudget(id)
        }
        evaluateBudgetAlerts()
    }

    suspend fun saveRecurring(rule: RecurringTransaction) {
        dao.upsertRecurringTransaction(rule.toEntity())
        processDueRecurring()
    }

    suspend fun deleteRecurring(id: String) {
        dao.deleteRecurringTransaction(id)
    }

    suspend fun processDueRecurring(): Int = recurringMutex.withLock {
        val rules = dao.getRecurringTransactions().map { it.toDomain() }
        val result = RecurringEngine.generateDue(rules, LocalDate.now())
        if (result.created.isEmpty()) return@withLock 0

        dao.upsertTransactions(result.created.map { it.transaction.toEntity() })
        dao.upsertRecurringTransactions(result.updatedRules.map { it.toEntity() })
        refreshWidget()

        val currency = settings.currency.value
        for (item in result.created) {
            if (item.rule.notifyWhenAdded) {
                NotificationHelper.postRecurringAdded(appContext, item.transaction, currency)
            }
        }
        evaluateBudgetAlerts()
        result.created.size
    }

    suspend fun saveSavingsGoal(goal: SavingsGoal) {
        dao.upsertSavingsGoal(goal.toEntity())
    }

    suspend fun contributeToGoal(goalId: String, amountDelta: Double) {
        val goal = dao.getSavingsGoals().firstOrNull { it.id == goalId }?.toDomain() ?: return
        val nextSaved = (goal.savedAmount + amountDelta).coerceAtLeast(0.0)
        dao.upsertSavingsGoal(goal.copy(savedAmount = nextSaved).toEntity())
    }

    suspend fun deleteSavingsGoal(id: String) {
        dao.deleteSavingsGoal(id)
    }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        Backup.encode(dao.getTransactions().map { it.toDomain() })
    }

    /** Merges the file into existing data by id (existing rows with the same id are overwritten). */
    suspend fun importJson(text: String): Int = withContext(Dispatchers.IO) {
        val imported = Backup.decode(text)
        dao.upsertTransactions(imported.map { it.toEntity() })
        refreshWidget()
        evaluateBudgetAlerts()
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

    private suspend fun evaluateBudgetAlerts() {
        val today = LocalDate.now()
        val monthKey = AnalyticsCalculator.budgetKey(today.monthValue, today.year)
        val overallLimit = dao.getBudgets().firstOrNull { it.monthKey == monthKey }?.amount ?: 0.0
        val categoryLimits = dao.getCategoryBudgets(monthKey).associate { it.categoryId to it.amount }
        if (overallLimit <= 0.0 && categoryLimits.isEmpty()) return

        val catalog = settings.catalog.value
        val currency = settings.currency.value
        val analytics = AnalyticsCalculator.compute(
            transactions = dao.getTransactions().map { it.toDomain() },
            month = today.monthValue,
            year = today.year,
            budgets = mapOf(monthKey to overallLimit),
            today = today,
            categoryName = { id -> catalog.category(id).displayName },
            formatMoney = { amount -> Money.format(amount, currency) },
        )

        val alerts = BudgetAlertEvaluator.evaluate(
            monthKey = monthKey,
            overallSpent = analytics.totalSpent,
            overallLimit = overallLimit,
            categorySpent = analytics.spendingByCategory,
            categoryLimits = categoryLimits,
            categoryName = { id -> catalog.category(id).displayName },
            alreadyAlertedKeys = settings.readAlertedBudgetKeys(),
        )
        if (alerts.isEmpty()) return

        val newKeys = alerts.flatMap { it.keysToRecord }.toSet()
        settings.addAlertedBudgetKeys(newKeys)
        for (alert in alerts) {
            NotificationHelper.postBudgetAlert(appContext, alert, currency)
        }
    }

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
