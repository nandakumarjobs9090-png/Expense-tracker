package com.innout.app.data

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TransactionType(val key: String, val displayName: String) {
    EXPENSE("expense", "Expense"),
    INCOME("income", "Income");

    companion object {
        fun fromKey(key: String?): TransactionType = entries.firstOrNull { it.key == key } ?: EXPENSE
    }
}

enum class PaymentMethod(val key: String, val displayName: String, val shortLabel: String) {
    UNSPECIFIED("unspecified", "Other", "Other"),
    DEBIT_CARD("debit_card", "Debit Card", "Debit"),
    CREDIT_CARD("credit_card", "Credit Card", "Credit");

    companion object {
        fun fromKey(key: String?): PaymentMethod = entries.firstOrNull { it.key == key } ?: UNSPECIFIED
    }
}

/** Built-in expense and income categories. */
enum class BuiltInCategory(
    val key: String,
    val displayName: String,
    val iconKey: String,
    val colorHex: String,
) {
    FOOD("food", "Food", "cart", "#3B9E6D"),
    EATING_OUT("eatingOut", "Eating Out", "restaurant", "#369996"),
    RENT("rent", "Rent", "home", "#945EC2"),
    SHOPPING("shopping", "Shopping", "bag", "#CC8844"),
    ENTERTAINMENT("entertainment", "Entertainment", "tv", "#C75875"),
    TRANSPORTATION("transportation", "Transportation", "car", "#4A74C4"),
    UTILITIES("utilities", "Utilities", "bolt", "#BFA03F"),
    SUBSCRIPTIONS("subscriptions", "Subscriptions", "repeat", "#458FAF"),
    HEALTHCARE("healthcare", "Healthcare", "heart", "#C95B55"),
    EDUCATION("education", "Education", "book", "#6664B8"),
    OTHERS("others", "Others", "more", "#717B8A");

    val categoryId: String get() = "$BUILTIN_PREFIX$key"

    companion object {
        const val BUILTIN_PREFIX = "builtin-"

        fun fromCategoryId(id: String): BuiltInCategory? {
            if (!id.startsWith(BUILTIN_PREFIX)) return null
            val key = id.removePrefix(BUILTIN_PREFIX)
            return entries.firstOrNull { it.key == key }
        }

        fun fromKey(key: String?): BuiltInCategory? = entries.firstOrNull { it.key == key }
    }
}

@Serializable
data class FinanceCategory(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: String,
    val isCustom: Boolean,
) {
    val displayName: String get() = name

    companion object {
        val builtIn: List<FinanceCategory> = BuiltInCategory.entries.map { it.toFinanceCategory() }
        val fallback: FinanceCategory = BuiltInCategory.OTHERS.toFinanceCategory()
    }
}

fun BuiltInCategory.toFinanceCategory() = FinanceCategory(
    id = categoryId,
    name = displayName,
    iconKey = iconKey,
    colorHex = colorHex,
    isCustom = false,
)

@Serializable
data class CategoryCatalogState(
    val orderedCategoryIds: List<String> = emptyList(),
    val customCategories: List<FinanceCategory> = emptyList(),
    val builtInOverrides: Map<String, FinanceCategory> = emptyMap(),
    val hiddenCategoryIds: Set<String> = emptySet(),
)

/** A single income or expense. [dateMillis] is epoch milliseconds, interpreted in the device time zone. */
data class Transaction(
    val id: String,
    val title: String,
    val amount: Double,
    val dateMillis: Long,
    val categoryId: String,
    val type: TransactionType,
    val notes: String?,
    val paymentMethod: PaymentMethod = PaymentMethod.UNSPECIFIED,
    val cardLast4: String? = null,
) {
    val localDate: LocalDate
        get() = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
}

@Serializable
data class PendingSmsCapture(
    val id: String,
    val amount: Double,
    val title: String,
    val typeKey: String,
    val categoryId: String?,
    val sender: String?,
    val rawMessage: String,
    val cardLast4: String?,
    val cardRuleKey: String?,
    val timestampMillis: Long,
    val sourceLabel: String = "SMS",
)

data class Currency(val code: String, val symbol: String, val name: String)

val availableCurrencies: List<Currency> = listOf(
    Currency("USD", "$", "US Dollar"),
    Currency("EUR", "€", "Euro"),
    Currency("MDL", "L", "Moldovan Leu"),
    Currency("GBP", "£", "British Pound"),
    Currency("JPY", "¥", "Japanese Yen"),
    Currency("CAD", "$", "Canadian Dollar"),
    Currency("AUD", "$", "Australian Dollar"),
    Currency("CHF", "Fr", "Swiss Franc"),
    Currency("CNY", "¥", "Chinese Yuan"),
    Currency("INR", "₹", "Indian Rupee"),
    Currency("RUB", "₽", "Russian Ruble"),
)

enum class AppTheme(val key: String, val displayName: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): AppTheme = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class RecurrenceFrequency(val key: String, val displayName: String) {
    DAILY("daily", "Daily"),
    WEEKLY("weekly", "Weekly"),
    MONTHLY("monthly", "Monthly"),
    YEARLY("yearly", "Yearly");

    fun nextDate(from: LocalDate): LocalDate = when (this) {
        DAILY -> from.plusDays(1)
        WEEKLY -> from.plusWeeks(1)
        MONTHLY -> from.plusMonths(1)
        YEARLY -> from.plusYears(1)
    }

    companion object {
        fun fromKey(key: String?): RecurrenceFrequency =
            entries.firstOrNull { it.key == key } ?: MONTHLY
    }
}

data class RecurringTransaction(
    val id: String,
    val title: String,
    val amount: Double,
    val categoryId: String,
    val type: TransactionType,
    val notes: String?,
    val frequency: RecurrenceFrequency,
    val nextDueDate: LocalDate,
    val notifyWhenAdded: Boolean,
    val enabled: Boolean,
)

data class CategoryBudget(
    val id: String,
    val monthKey: String,
    val categoryId: String,
    val amount: Double,
)

data class SavingsGoal(
    val id: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val targetDate: LocalDate?,
    val colorHex: String,
    val iconKey: String,
) {
    val progress: Double
        get() = if (targetAmount > 0) (savedAmount / targetAmount).coerceIn(0.0, 1.0) else 0.0
}
