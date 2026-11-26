package com.innout.app

import com.innout.app.data.AnalyticsCalculator
import com.innout.app.data.ForecastCalculator
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ForecastCalculatorTest {

    @Test
    fun computesProjectedNetSavingsAndBudgetVariance() {
        val zone = ZoneId.of("UTC")
        val txs = listOf(
            Transaction(
                id = "1",
                title = "Salary",
                amount = 3000.0,
                dateMillis = LocalDate.of(2026, 3, 1).atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
                categoryId = "builtin-others",
                type = TransactionType.INCOME,
                notes = null,
            ),
            Transaction(
                id = "2",
                title = "Food",
                amount = 50.0,
                dateMillis = LocalDate.of(2026, 3, 2).atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
                categoryId = "builtin-food",
                type = TransactionType.EXPENSE,
                notes = null,
            ),
        )
        val analytics = AnalyticsCalculator.compute(
            transactions = txs,
            month = 3,
            year = 2026,
            budgets = mapOf("03-2026" to 2000.0),
            today = LocalDate.of(2026, 3, 15),
            categoryName = { it },
            formatMoney = { it.toString() },
        )
        val forecast = ForecastCalculator.compute(analytics)
        // Average daily spend on active days = 50 -> 50 * 31 = 1550 projected spend
        assertEquals(1550.0, forecast.projectedSpend, 0.001)
        assertEquals(3000.0 - 1550.0, forecast.projectedNetSavings, 0.001)
        assertEquals(2000.0 - 1550.0, forecast.budgetVariance ?: 0.0, 0.001)
    }
}
