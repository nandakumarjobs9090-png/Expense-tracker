package com.innout.app

import com.innout.app.data.AnalyticsCalculator
import com.innout.app.data.PaymentMethod
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AnalyticsTest {

    private fun tx(
        date: LocalDate,
        amount: Double,
        category: String = "builtin-food",
        type: TransactionType = TransactionType.EXPENSE,
        paymentMethod: PaymentMethod = PaymentMethod.UNSPECIFIED,
    ) = Transaction(
        id = "${date}-${amount}-${category}-${type}-${paymentMethod.key}",
        title = "t",
        amount = amount,
        dateMillis = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        categoryId = category,
        type = type,
        notes = null,
        paymentMethod = paymentMethod,
    )

    private fun compute(
        list: List<Transaction>,
        month: Int = 3,
        year: Int = 2026,
        budgets: Map<String, Double> = emptyMap(),
        today: LocalDate = LocalDate.of(2026, 3, 15),
    ) = AnalyticsCalculator.compute(list, month, year, budgets, today, { it }, { "$it" })

    @Test
    fun budgetKeyIsZeroPaddedMonthDashYear() {
        assertEquals("03-2026", AnalyticsCalculator.budgetKey(3, 2026))
        assertEquals("12-2025", AnalyticsCalculator.budgetKey(12, 2025))
    }

    @Test
    fun totalsOnlyCountTheSelectedMonth() {
        val state = compute(
            listOf(
                tx(LocalDate.of(2026, 3, 2), 40.0, paymentMethod = PaymentMethod.DEBIT_CARD),
                tx(LocalDate.of(2026, 3, 9), 60.0, "builtin-rent", paymentMethod = PaymentMethod.CREDIT_CARD),
                tx(LocalDate.of(2026, 3, 10), 500.0, type = TransactionType.INCOME),
                tx(LocalDate.of(2026, 2, 28), 999.0, paymentMethod = PaymentMethod.DEBIT_CARD),
            )
        )
        assertEquals(100.0, state.totalSpent, 0.001)
        assertEquals(40.0, state.debitSpent, 0.001)
        assertEquals(60.0, state.creditSpent, 0.001)
        assertEquals(0.0, state.unspecifiedSpent, 0.001)
        assertEquals(500.0, state.totalIncome, 0.001)
        assertEquals(400.0, state.netCashflow, 0.001)
        assertEquals("builtin-rent", state.biggestExpenseCategory?.first)
        assertEquals(31, state.dailySpending.size)
    }

    @Test
    fun averageAndProjectionUseOnlyDaysWithSpending() {
        val state = compute(listOf(tx(LocalDate.of(2026, 3, 2), 30.0), tx(LocalDate.of(2026, 3, 3), 10.0)))
        assertEquals(20.0, state.averageDailySpend, 0.001)
        assertEquals(20.0 * 31, state.projectedMonthlySpend, 0.001)
    }

    @Test
    fun emptyMonthProjectsToTotalSpent() {
        val state = compute(emptyList())
        assertEquals(0.0, state.projectedMonthlySpend, 0.001)
        assertNull(state.biggestExpenseCategory)
        assertNull(state.mostActiveWeekday)
    }

    @Test
    fun daysRemainingForCurrentPastAndFutureMonths() {
        val budgets = mapOf("03-2026" to 310.0, "02-2026" to 100.0, "04-2026" to 300.0)
        // today = Mar 15, month ends Mar 31 -> 16 days left, nothing spent -> 310 / 16
        val current = compute(emptyList(), 3, 2026, budgets)
        assertEquals(16, current.daysRemainingInMonth)
        assertEquals(310.0 / 16, current.budgetRemainingPerDay, 0.001)

        val past = compute(emptyList(), 2, 2026, budgets)
        assertEquals(0, past.daysRemainingInMonth)
        assertEquals(0.0, past.budgetRemainingPerDay, 0.001)

        val future = compute(emptyList(), 4, 2026, budgets)
        assertEquals(30, future.daysRemainingInMonth)
        assertEquals(10.0, future.budgetRemainingPerDay, 0.001)
    }

    @Test
    fun budgetAlertThresholds() {
        val budgets = mapOf("03-2026" to 100.0)
        val alert = compute(listOf(tx(LocalDate.of(2026, 3, 5), 95.0)), budgets = budgets)
        assertEquals("Budget Alert", alert.insights.first().title)

        val notice = compute(listOf(tx(LocalDate.of(2026, 3, 5), 80.0)), budgets = budgets)
        assertEquals("Budget Notice", notice.insights.first().title)

        val none = compute(listOf(tx(LocalDate.of(2026, 3, 5), 10.0)), budgets = budgets)
        assertTrue(none.insights.none { it.title.startsWith("Budget") })
    }

    @Test
    fun underBudgetNeedsFewerThanSevenDaysLeft() {
        val budgets = mapOf("03-2026" to 1000.0)
        val state = compute(
            listOf(tx(LocalDate.of(2026, 3, 5), 100.0)),
            budgets = budgets,
            today = LocalDate.of(2026, 3, 28),
        )
        assertTrue(state.insights.any { it.title == "Under Budget" })
    }

    @Test
    fun categoryTrendsComparePreviousMonth() {
        val state = compute(
            listOf(
                tx(LocalDate.of(2026, 2, 10), 100.0, "builtin-food"),
                tx(LocalDate.of(2026, 3, 10), 200.0, "builtin-food"),
                tx(LocalDate.of(2026, 2, 11), 100.0, "builtin-shopping"),
                tx(LocalDate.of(2026, 3, 11), 50.0, "builtin-shopping"),
            )
        )
        val food = state.categoryTrends.first { it.categoryId == "builtin-food" }
        assertEquals(100.0, food.percentChange, 0.001)
        assertEquals("builtin-food", state.fastestGrowingCategory?.first)
        assertTrue(state.insights.any { it.title == "Spending Increase" })
        assertTrue(state.insights.any { it.title == "Spending Decrease" })
    }

    @Test
    fun monthlyTrendsCoverSixMonthsEndingToday() {
        val state = compute(emptyList())
        assertEquals(6, state.monthlyTrends.size)
        assertEquals(10, state.monthlyTrends.first().month) // Oct 2025
        assertEquals(2025, state.monthlyTrends.first().year)
        assertEquals(3, state.monthlyTrends.last().month)
        assertEquals(2026, state.monthlyTrends.last().year)
    }

    @Test
    fun projectedOverspendingInsightAppears() {
        val budgets = mapOf("03-2026" to 100.0)
        val state = compute(listOf(tx(LocalDate.of(2026, 3, 2), 10.0)), budgets = budgets)
        assertTrue(state.insights.any { it.title == "Projected Overspending" })
    }

    @Test
    fun weekendSpenderPattern() {
        // March 2026: the 7th and 8th are Saturday and Sunday.
        val state = compute(
            listOf(tx(LocalDate.of(2026, 3, 7), 300.0), tx(LocalDate.of(2026, 3, 8), 300.0), tx(LocalDate.of(2026, 3, 4), 10.0))
        )
        assertEquals("Weekend Spender", state.weekdayVsWeekend?.title)
        assertNotNull(state.mostActiveWeekday)
    }

    @Test
    fun suggestedBudgetAveragesLastThreeTrendMonthsAndRoundsUpToTens() {
        // Trend window with today = Mar 15 2026 is Oct..Mar; the last three are Jan, Feb, Mar.
        val list = listOf(
            tx(LocalDate.of(2026, 1, 5), 100.0),
            tx(LocalDate.of(2026, 2, 5), 200.0),
            tx(LocalDate.of(2026, 3, 5), 300.0),
        )
        // avg 200 * 1.1 = 220 exactly -> stays 220 (a naive `* 1.1` in floating point would give 230)
        assertEquals(220.0, compute(list).suggestedBudget, 0.001)
        // avg 100 -> 110
        assertEquals(110.0, compute(listOf(tx(LocalDate.of(2026, 2, 5), 300.0))).suggestedBudget, 0.001)
    }

    @Test
    fun budgetHistoryClassifiesPastMonthsByCompliance() {
        val budgets = mapOf("02-2026" to 100.0, "01-2026" to 100.0, "12-2025" to 100.0, "03-2026" to 100.0)
        val state = compute(
            listOf(
                tx(LocalDate.of(2026, 2, 5), 95.0),   // 95%  -> blue
                tx(LocalDate.of(2026, 1, 5), 80.0),   // 80%  -> green
                tx(LocalDate.of(2025, 12, 5), 150.0), // 150% -> red
                tx(LocalDate.of(2026, 3, 5), 500.0),  // current month is excluded
            ),
            budgets = budgets,
        )
        val tones = state.budgetHistory.associate { it.month to it.tone }
        assertEquals(3, state.budgetHistory.size)
        assertEquals(com.innout.app.data.Tone.BLUE, tones[2])
        assertEquals(com.innout.app.data.Tone.GREEN, tones[1])
        assertEquals(com.innout.app.data.Tone.RED, tones[12])
    }
}
