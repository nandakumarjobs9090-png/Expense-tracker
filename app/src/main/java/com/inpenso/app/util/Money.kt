package com.inpenso.app.util

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object Money {
    /** Formats [amount] as currency for [currencyCode], using the device locale for grouping/placement. */
    fun format(amount: Double, currencyCode: String): String {
        val format = NumberFormat.getCurrencyInstance(Locale.getDefault())
        runCatching { format.currency = Currency.getInstance(currencyCode) }
        return format.format(amount)
    }

    /** Parses user-typed decimal input, tolerating a comma as the decimal separator. */
    fun parse(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()

    /** Plain editable representation (no grouping, no trailing ".0"). */
    fun editable(amount: Double): String {
        if (amount == 0.0) return ""
        return if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()
    }
}
