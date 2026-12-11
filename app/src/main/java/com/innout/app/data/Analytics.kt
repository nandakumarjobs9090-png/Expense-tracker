package com.innout.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/** Semantic colour for an insight/pattern card; the UI maps these to theme colours. */
enum class Tone { GREEN, BLUE, ORANGE, RED, PURPLE }

data class SpendingInsight(val tone: Tone, val title: String, val description: String, val iconKey: String)

data class PatternAnalysis(val title: String, val description: String, val iconKey: String, val tone: Tone)

data class DailySpending(val date: LocalDate, val amount: Double) {
    val dayOfMonth: Int get() = date.dayOfMonth
}

data class MerchantStat(val name: String, val count: Int, val totalAmount: Double)

data class MonthlyTrend(val month: Int, val year: Int, val amount: Double) {
    val monthName: String
        get() = java.time.Month.of(month).getDisplayName(TextStyle.SHORT, Locale.getDefault())
}

data class CategoryTrend(val categoryId: String, val previousAmount: Double, val currentAmount: Double) {
    val percentChange: Double
        get() = if (previousAmount > 0) ((currentAmount - previousAmount) / previousAmount) * 100
        else if (currentAmount > 0) 100.0 else 0.0
    val isIncreasing: Boolean get() = currentAmount > previousAmount
}

data class AnalyticsState(
    val month: Int,
    val year: Int,
    val totalSpent: Double,
    val totalIncome: Double,
    val debitSpent: Double = 0.0,
    val creditSpent: Double = 0.0,
    val unspecifiedSpent: Double = 0.0,
    val debitCount: Int = 0,
    val creditCount: Int = 0,
    val unspecifiedCount: Int = 0,
    val topMerchants: List<MerchantStat> = emptyList(),
    val spendingByCategory: Map<String, Double>,
    val incomeByCategory: Map<String, Double>,
    val dailySpending: List<DailySpending>,
    val monthlyTrends: List<MonthlyTrend>,
    val categoryTrends: List<CategoryTrend>,
    val insights: List<SpendingInsight>,
    val averageDailySpend: Double,
    val projectedMonthlySpend: Double,
    val biggestExpenseCategory: Pair<String, Double>?,
    val fastestGrowingCategory: Pair<String, Double>?,
    val budget: Double,
    val budgetRemainingPerDay: Double,
    val daysRemainingInMonth: Int,
    val mostActiveWeekday: String?,
    val weekdayVsWeekend: PatternAnalysis?,
    val monthlyPattern: PatternAnalysis?,
    val budgetHistory: List<BudgetCompliance>,
) {
    val netCashflow: Double get() = totalIncome - totalSpent

    /**
     * Suggested next-month budget: the last three months of the trend (including the current one)
     * averaged and raised 10%, rounded up to the next 10. Falls back to the projection + 5%.
     */
    val suggestedBudget: Double
        get() {
            if (monthlyTrends.size >= 3) {
                val recent = monthlyTrends.takeLast(3)
                val average = recent.sumOf { it.amount } / recent.size
                return kotlin.math.ceil(average * 11.0 / 100.0) * 10.0
            }
            if (projectedMonthlySpend > 0) return kotlin.math.ceil(projectedMonthlySpend * 105.0 / 1000.0) * 10.0
            return 0.0
        }
}

/** One past month's spending as a share of that month's budget (only months that had a budget). */
data class BudgetCompliance(val month: Int, val year: Int, val monthName: String, val percent: Double, val tone: Tone)

/**
 * Pure-Kotlin analytics engine. No Android dependencies, so it is unit-testable on the JVM.
 */
object AnalyticsCalculator {

    fun budgetKey(month: Int, year: Int): String = String.format(Locale.ROOT, "%02d-%d", month, year)

    fun compute(
        transactions: List<Transaction>,
        month: Int,
        year: Int,
        budgets: Map<String, Double>,
        today: LocalDate,
        categoryName: (String) -> String,
        formatMoney: (Double) -> String,
    ): AnalyticsState {
        fun inMonth(t: Transaction, m: Int, y: Int): Boolean {
            val d = t.localDate
            return d.monthValue == m && d.year == y
        }

        val monthTransactions = transactions.filter { inMonth(it, month, year) }
        val expenses = monthTransactions.filter { it.type == TransactionType.EXPENSE }
        val incomes = monthTransactions.filter { it.type == TransactionType.INCOME }

        val totalSpent = expenses.sumOf { it.amount }
        val totalIncome = incomes.sumOf { it.amount }
        val debitExpenses = expenses.filter { it.paymentMethod == PaymentMethod.DEBIT_CARD }
        val creditExpenses = expenses.filter { it.paymentMethod == PaymentMethod.CREDIT_CARD }
        val unspecifiedExpenses = expenses.filter { it.paymentMethod == PaymentMethod.UNSPECIFIED }
        val debitSpent = debitExpenses.sumOf { it.amount }
        val creditSpent = creditExpenses.sumOf { it.amount }
        val unspecifiedSpent = unspecifiedExpenses.sumOf { it.amount }
        val topMerchants = expenses
            .groupBy { it.title.trim().ifEmpty { categoryName(it.categoryId) } }
            .entries
            .map { (name, items) -> MerchantStat(name = name, count = items.size, totalAmount = items.sumOf { it.amount }) }
            .sortedByDescending { it.totalAmount }
            .take(5)
        val spendingByCategory = totalsByCategory(expenses)
        val incomeByCategory = totalsByCategory(incomes)
        val biggest = spendingByCategory.maxByOrNull { it.value }?.let { it.key to it.value }

        // ---- daily spending ----
        val firstDay = LocalDate.of(year, month, 1)
        val daysInMonth = firstDay.lengthOfMonth()
        val byDay = expenses.groupBy { it.localDate }
        val daily = (0 until daysInMonth).map { offset ->
            val date = firstDay.plusDays(offset.toLong())
            DailySpending(date, byDay[date]?.sumOf { it.amount } ?: 0.0)
        }
        val daysWithSpend = daily.filter { it.amount > 0 }
        val averageDaily = if (daysWithSpend.isNotEmpty()) daysWithSpend.sumOf { it.amount } / daysWithSpend.size else 0.0
        val projected = if (averageDaily > 0) averageDaily * daily.size else totalSpent

        // ---- last six months, counted back from today (not from the selected month) ----
        val currentYm = YearMonth.from(today)
        val trends = (0 until 6).map { index ->
            val ym = currentYm.minusMonths(index.toLong())
            val amount = transactions
                .filter { it.type == TransactionType.EXPENSE && inMonth(it, ym.monthValue, ym.year) }
                .sumOf { it.amount }
            MonthlyTrend(ym.monthValue, ym.year, amount)
        }.sortedWith(compareBy({ it.year }, { it.month }))

        // ---- category trends vs. previous month ----
        val previousYm = YearMonth.of(year, month).minusMonths(1)
        val previousExpenses = transactions.filter {
            it.type == TransactionType.EXPENSE && inMonth(it, previousYm.monthValue, previousYm.year)
        }
        val previousTotals = totalsByCategory(previousExpenses)
        val categoryTrends = (spendingByCategory.keys + previousTotals.keys).mapNotNull { id ->
            val current = spendingByCategory[id] ?: 0.0
            val previous = previousTotals[id] ?: 0.0
            if (current > 0 || previous > 0) CategoryTrend(id, previous, current) else null
        }
        val fastestGrowing = categoryTrends
            .filter { it.previousAmount > 0 && it.currentAmount > it.previousAmount }
            .maxByOrNull { it.percentChange }
            ?.let { it.categoryId to it.percentChange }

        // ---- budget ----
        val budget = budgets[budgetKey(month, year)] ?: 0.0
        val endOfMonth = firstDay.withDayOfMonth(daysInMonth)
        val daysRemaining: Int
        val perDay: Double
        when {
            endOfMonth.isBefore(today) -> { daysRemaining = 0; perDay = 0.0 }
            firstDay.isAfter(today) -> { daysRemaining = endOfMonth.dayOfMonth; perDay = budget / daysRemaining }
            else -> {
                daysRemaining = ChronoUnit.DAYS.between(today, endOfMonth).toInt()
                val remaining = max(0.0, budget - totalSpent)
                perDay = if (daysRemaining > 0) remaining / daysRemaining else 0.0
            }
        }

        val insights = buildInsights(
            budget = budget,
            totalSpent = totalSpent,
            daysRemaining = daysRemaining,
            fastestGrowing = fastestGrowing,
            categoryTrends = categoryTrends,
            projected = projected,
            categoryName = categoryName,
            formatMoney = formatMoney,
        )

        return AnalyticsState(
            month = month,
            year = year,
            totalSpent = totalSpent,
            totalIncome = totalIncome,
            debitSpent = debitSpent,
            creditSpent = creditSpent,
            unspecifiedSpent = unspecifiedSpent,
            debitCount = debitExpenses.size,
            creditCount = creditExpenses.size,
            unspecifiedCount = unspecifiedExpenses.size,
            topMerchants = topMerchants,
            spendingByCategory = spendingByCategory,
            incomeByCategory = incomeByCategory,
            dailySpending = daily,
            monthlyTrends = trends,
            categoryTrends = categoryTrends,
            insights = insights,
            averageDailySpend = averageDaily,
            projectedMonthlySpend = projected,
            biggestExpenseCategory = biggest,
            fastestGrowingCategory = fastestGrowing,
            budget = budget,
            budgetRemainingPerDay = perDay,
            daysRemainingInMonth = daysRemaining,
            mostActiveWeekday = mostActiveWeekday(daily),
            weekdayVsWeekend = weekdayVsWeekend(daily),
            monthlyPattern = monthlyPattern(daily),
            budgetHistory = trends.dropLast(1).mapNotNull { trend ->
                val monthBudget = budgets[budgetKey(trend.month, trend.year)]
                if (monthBudget == null || monthBudget <= 0) return@mapNotNull null
                val percent = (trend.amount / monthBudget) * 100
                val tone = when {
                    percent <= 90 -> Tone.GREEN
                    percent <= 100 -> Tone.BLUE
                    percent <= 110 -> Tone.ORANGE
                    else -> Tone.RED
                }
                BudgetCompliance(trend.month, trend.year, trend.monthName, percent, tone)
            },
        )
    }

    private fun totalsByCategory(list: List<Transaction>): Map<String, Double> {
        val totals = LinkedHashMap<String, Double>()
        for (t in list) totals[t.categoryId] = (totals[t.categoryId] ?: 0.0) + t.amount
        return totals
    }

    private fun buildInsights(
        budget: Double,
        totalSpent: Double,
        daysRemaining: Int,
        fastestGrowing: Pair<String, Double>?,
        categoryTrends: List<CategoryTrend>,
        projected: Double,
        categoryName: (String) -> String,
        formatMoney: (Double) -> String,
    ): List<SpendingInsight> {
        val result = mutableListOf<SpendingInsight>()

        if (budget > 0) {
            val percentUsed = (totalSpent / budget) * 100
            if (percentUsed >= 90) {
                result += SpendingInsight(Tone.RED, "Budget Alert", "You've used ${percentUsed.toInt()}% of your monthly budget.", "warning")
            } else if (percentUsed >= 75) {
                result += SpendingInsight(Tone.ORANGE, "Budget Notice", "You've used ${percentUsed.toInt()}% of your monthly budget.", "bell")
            } else if (daysRemaining < 7 && percentUsed < 60) {
                result += SpendingInsight(Tone.GREEN, "Under Budget", "Great job! You're under budget this month.", "check")
            }
        }

        if (fastestGrowing != null && fastestGrowing.second > 30) {
            result += SpendingInsight(
                Tone.RED, "Spending Increase",
                "${categoryName(fastestGrowing.first)} spending increased by ${fastestGrowing.second.toInt()}% from last month.",
                "trend_up",
            )
        }

        val bestReduction = categoryTrends
            .filter { it.previousAmount > 0 && it.currentAmount < it.previousAmount && abs(it.percentChange) > 20 }
            .minByOrNull { it.percentChange }
        if (bestReduction != null) {
            result += SpendingInsight(
                Tone.GREEN, "Spending Decrease",
                "You reduced ${categoryName(bestReduction.categoryId)} spending by ${abs(bestReduction.percentChange).toInt()}%.",
                "trend_down",
            )
        }

        if (projected > budget && budget > 0) {
            result += SpendingInsight(
                Tone.RED, "Projected Overspending",
                "At this rate, you might exceed your budget by ${formatMoney(projected - budget)}.",
                "chart",
            )
        }
        return result
    }

    private fun mostActiveWeekday(daily: List<DailySpending>): String? {
        val withSpend = daily.filter { it.amount > 0 }
        if (withSpend.isEmpty()) return null
        return withSpend
            .groupBy { it.date.dayOfWeek }
            .mapValues { (_, days) -> days.sumOf { it.amount } / days.size }
            .maxByOrNull { it.value }
            ?.key
            ?.getDisplayName(TextStyle.FULL, Locale.getDefault())
    }

    private fun weekdayVsWeekend(daily: List<DailySpending>): PatternAnalysis? {
        if (daily.none { it.amount > 0 }) return null
        val (weekend, weekday) = daily.partition {
            it.date.dayOfWeek == DayOfWeek.SATURDAY || it.date.dayOfWeek == DayOfWeek.SUNDAY
        }
        val weekdayAvg = weekday.sumOf { it.amount } / max(1, weekday.size)
        val weekendAvg = weekend.sumOf { it.amount } / max(1, weekend.size)
        val ratio = if (weekdayAvg > 0) weekendAvg / weekdayAvg else 0.0

        return when {
            ratio > 1.5 -> PatternAnalysis(
                "Weekend Spender", "You spend ${(ratio * 100).toInt()}% more on weekends compared to weekdays", "party", Tone.ORANGE,
            )
            ratio > 1.1 -> PatternAnalysis(
                "Slightly Higher Weekend Spending", "Your weekend spending is moderately higher than weekdays", "calendar_plus", Tone.BLUE,
            )
            ratio < 0.7 -> PatternAnalysis(
                "Weekday Focused", "You spend significantly more on weekdays than weekends", "briefcase", Tone.PURPLE,
            )
            else -> PatternAnalysis(
                "Balanced Spending", "Your spending is fairly consistent throughout the week", "equal", Tone.GREEN,
            )
        }
    }

    private fun monthlyPattern(daily: List<DailySpending>): PatternAnalysis? {
        if (daily.none { it.amount > 0 }) return null
        val early = daily.filter { it.dayOfMonth <= 10 }.map { it.amount }
        val mid = daily.filter { it.dayOfMonth in 11..20 }.map { it.amount }
        val late = daily.filter { it.dayOfMonth > 20 }.map { it.amount }

        val earlyAvg = early.sum() / max(1, early.size)
        val midAvg = mid.sum() / max(1, mid.size)
        val lateAvg = late.sum() / max(1, late.size)
        val maxAvg = max(earlyAvg, max(midAvg, lateAvg))

        return when {
            maxAvg == earlyAvg && earlyAvg > midAvg * 1.3 && earlyAvg > lateAvg * 1.3 -> PatternAnalysis(
                "Early Month Spender", "You tend to spend more in the first part of the month", "calendar_plus", Tone.GREEN,
            )
            maxAvg == lateAvg && lateAvg > earlyAvg * 1.3 && lateAvg > midAvg * 1.3 -> PatternAnalysis(
                "End of Month Spender", "Your spending increases toward the end of the month", "calendar_alert", Tone.RED,
            )
            maxAvg == midAvg && midAvg > earlyAvg * 1.3 && midAvg > lateAvg * 1.3 -> PatternAnalysis(
                "Mid-Month Spike", "Your spending peaks in the middle of the month", "pulse", Tone.ORANGE,
            )
            else -> PatternAnalysis(
                "Consistent Throughout Month", "Your spending is fairly evenly distributed throughout the month", "equal", Tone.BLUE,
            )
        }
    }
}
