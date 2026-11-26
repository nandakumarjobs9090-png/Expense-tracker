package com.innout.app

import com.innout.app.data.CategoryCatalog
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import com.innout.app.reports.ReportGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class ReportGeneratorTest {

    @Test
    fun csvEscapesCommasQuotesAndFormatsRows() {
        val catalog = CategoryCatalog(CategoryCatalog.initialState())
        val zone = ZoneId.of("UTC")
        val dateMillis = LocalDate.of(2026, 3, 15).atTime(14, 30).atZone(zone).toInstant().toEpochMilli()
        val tx = Transaction(
            id = "1",
            title = "Coffee, \"Large\"",
            amount = 4.5,
            dateMillis = dateMillis,
            categoryId = "builtin-eatingOut",
            type = TransactionType.EXPENSE,
            notes = "With\nfriend",
        )

        val csv = ReportGenerator.buildCsv(listOf(tx), catalog, "USD", zone)
        val lines = csv.trim().lines()
        assertEquals("Date,Time,Type,Title,Category,Amount,Currency,Notes", lines.first())
        assertTrue(csv.contains("\"Coffee, \"\"Large\"\"\""))
        assertTrue(csv.contains("Eating Out,4.50,USD,\"With\nfriend\""))
    }

    @Test
    fun transactionsForMonthFiltersAndSortsChronologically() {
        val zone = ZoneId.of("UTC")
        fun tx(id: String, day: Int, month: Int) = Transaction(
            id = id,
            title = id,
            amount = 10.0,
            dateMillis = LocalDate.of(2026, month, day).atTime(10, 0).atZone(zone).toInstant().toEpochMilli(),
            categoryId = "builtin-food",
            type = TransactionType.EXPENSE,
            notes = null,
        )

        val result = ReportGenerator.transactionsForMonth(
            listOf(tx("late", 20, 3), tx("feb", 28, 2), tx("early", 2, 3)),
            YearMonth.of(2026, 3),
            zone,
        )
        assertEquals(listOf("early", "late"), result.map { it.id })
    }
}
