package com.inpenso.app.data

import java.time.YearMonth

enum class SortOption(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    HIGHEST("Highest Amount"),
    LOWEST("Lowest Amount"),
    TITLE("Title A-Z"),
}

enum class TypeFilter(val label: String) {
    ALL("All"),
    EXPENSES("Expenses"),
    INCOMES("Incomes");

    fun matches(transaction: Transaction): Boolean = when (this) {
        ALL -> true
        EXPENSES -> transaction.type == TransactionType.EXPENSE
        INCOMES -> transaction.type == TransactionType.INCOME
    }
}

/**
 * State of the Transactions tab. Categories are tracked as an *excluded* set so that a category created
 * later is shown by default (equivalent to iOS, which auto-selects newly appearing categories).
 */
data class TransactionFilters(
    val month: YearMonth = YearMonth.now(),
    val search: String = "",
    val sort: SortOption = SortOption.NEWEST,
    val type: TypeFilter = TypeFilter.ALL,
    val excludedCategoryIds: Set<String> = emptySet(),
)

object TransactionQuery {

    /** Applies month, search, category and type filters, then sorts. Port of `ExpensesListView.filteredExpenses`. */
    fun apply(
        transactions: List<Transaction>,
        filters: TransactionFilters,
        categoryName: (String) -> String,
    ): List<Transaction> {
        val query = filters.search.trim()
        val filtered = transactions.filter { t ->
            val date = t.localDate
            val matchesMonth = date.monthValue == filters.month.monthValue && date.year == filters.month.year
            val matchesSearch = query.isEmpty() ||
                t.title.contains(query, ignoreCase = true) ||
                categoryName(t.categoryId).contains(query, ignoreCase = true) ||
                (t.notes?.contains(query, ignoreCase = true) ?: false)
            val matchesCategory = t.categoryId !in filters.excludedCategoryIds
            matchesMonth && matchesSearch && matchesCategory && filters.type.matches(t)
        }
        return when (filters.sort) {
            SortOption.NEWEST -> filtered.sortedByDescending { it.dateMillis }
            SortOption.OLDEST -> filtered.sortedBy { it.dateMillis }
            SortOption.HIGHEST -> filtered.sortedByDescending { it.amount }
            SortOption.LOWEST -> filtered.sortedBy { it.amount }
            SortOption.TITLE -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
        }
    }

    /** Net total for a group: income counts positive, expenses negative (as in the iOS section header). */
    fun net(transactions: List<Transaction>): Double =
        transactions.sumOf { if (it.type == TransactionType.INCOME) it.amount else -it.amount }
}
