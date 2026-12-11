package com.innout.app

import com.innout.app.data.PaymentMethod
import com.innout.app.data.PaymentMethodFilter
import com.innout.app.data.SortOption
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionFilters
import com.innout.app.data.TransactionQuery
import com.innout.app.data.TransactionType
import com.innout.app.data.TypeFilter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class TransactionQueryTest {

    private fun tx(
        id: String,
        date: LocalDate,
        amount: Double,
        title: String = id,
        category: String = "builtin-food",
        type: TransactionType = TransactionType.EXPENSE,
        notes: String? = null,
        paymentMethod: PaymentMethod = PaymentMethod.UNSPECIFIED,
    ) = Transaction(
        id = id,
        title = title,
        amount = amount,
        dateMillis = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        categoryId = category,
        type = type,
        notes = notes,
        paymentMethod = paymentMethod,
    )

    private val march = YearMonth.of(2026, 3)
    private val sample = listOf(
        tx("coffee", LocalDate.of(2026, 3, 2), 4.5, "Coffee beans", notes = "for the office", paymentMethod = PaymentMethod.DEBIT_CARD),
        tx("rent", LocalDate.of(2026, 3, 1), 900.0, "March rent", "builtin-rent", paymentMethod = PaymentMethod.CREDIT_CARD),
        tx("salary", LocalDate.of(2026, 3, 5), 2000.0, "Salary", "builtin-others", TransactionType.INCOME),
        tx("old", LocalDate.of(2026, 2, 27), 10.0, "February thing"),
    )

    private fun ids(filters: TransactionFilters) =
        TransactionQuery.apply(sample, filters) { id -> if (id == "builtin-rent") "Rent" else "Food" }.map { it.id }

    @Test
    fun onlyTheSelectedMonthIsReturnedNewestFirst() {
        assertEquals(listOf("salary", "coffee", "rent"), ids(TransactionFilters(month = march)))
    }

    @Test
    fun searchMatchesTitleCategoryNameAndNotesIgnoringCase() {
        assertEquals(listOf("coffee"), ids(TransactionFilters(month = march, search = "BEANS")))
        assertEquals(listOf("rent"), ids(TransactionFilters(month = march, search = "rent")))
        assertEquals(listOf("coffee"), ids(TransactionFilters(month = march, search = "office")))
    }

    @Test
    fun typeFilterSeparatesIncomeFromExpenses() {
        assertEquals(listOf("salary"), ids(TransactionFilters(month = march, type = TypeFilter.INCOMES)))
        assertEquals(listOf("coffee", "rent"), ids(TransactionFilters(month = march, type = TypeFilter.EXPENSES)))
    }

    @Test
    fun excludedCategoriesAreHidden() {
        val filters = TransactionFilters(month = march, excludedCategoryIds = setOf("builtin-rent", "builtin-others"))
        assertEquals(listOf("coffee"), ids(filters))
    }

    @Test
    fun sortOptions() {
        assertEquals(listOf("rent", "coffee", "salary"), ids(TransactionFilters(month = march, sort = SortOption.OLDEST)))
        assertEquals(listOf("salary", "rent", "coffee"), ids(TransactionFilters(month = march, sort = SortOption.HIGHEST)))
        assertEquals(listOf("coffee", "rent", "salary"), ids(TransactionFilters(month = march, sort = SortOption.LOWEST)))
        assertEquals(listOf("coffee", "rent", "salary"), ids(TransactionFilters(month = march, sort = SortOption.TITLE)))
    }

    @Test
    fun netCountsIncomePositiveAndExpensesNegative() {
        assertEquals(2000.0 - 900.0 - 4.5, TransactionQuery.net(sample.take(3)), 0.001)
    }

    @Test
    fun paymentMethodFilterSeparatesDebitAndCredit() {
        assertEquals(listOf("coffee"), ids(TransactionFilters(month = march, paymentMethod = PaymentMethodFilter.DEBIT_CARD)))
        assertEquals(listOf("rent"), ids(TransactionFilters(month = march, paymentMethod = PaymentMethodFilter.CREDIT_CARD)))
        assertEquals(listOf("salary"), ids(TransactionFilters(month = march, paymentMethod = PaymentMethodFilter.OTHER)))
    }
}
