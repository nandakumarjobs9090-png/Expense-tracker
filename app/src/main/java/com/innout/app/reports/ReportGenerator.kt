package com.innout.app.reports

import com.innout.app.data.CategoryCatalog
import com.innout.app.data.Transaction
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Pure-Kotlin CSV & monthly filtering helper for reports. */
object ReportGenerator {

    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

    fun transactionsForMonth(
        transactions: List<Transaction>,
        month: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<Transaction> =
        transactions
            .filter { tx ->
                val localDate = Instant.ofEpochMilli(tx.dateMillis).atZone(zoneId).toLocalDate()
                localDate.year == month.year && localDate.monthValue == month.monthValue
            }
            .sortedBy { it.dateMillis }

    fun buildCsv(
        transactions: List<Transaction>,
        catalog: CategoryCatalog,
        currencyCode: String,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Date,Time,Type,Title,Category,Amount,Currency,Notes")
        for (tx in transactions.sortedBy { it.dateMillis }) {
            val zdt = Instant.ofEpochMilli(tx.dateMillis).atZone(zoneId)
            val categoryName = catalog.category(tx.categoryId).displayName
            val row = listOf(
                zdt.toLocalDate().format(dateFormatter),
                zdt.toLocalTime().format(timeFormatter),
                tx.type.displayName,
                tx.title,
                categoryName,
                String.format(Locale.ROOT, "%.2f", tx.amount),
                currencyCode,
                tx.notes.orEmpty(),
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    internal fun escapeCsv(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }
}
