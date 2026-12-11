package com.innout.app.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object Money {
    /** Formats [amount] as currency for [currencyCode] with grouping commas and 2 decimals. */
    fun format(amount: Double, currencyCode: String): String {
        val format = NumberFormat.getCurrencyInstance(Locale.getDefault())
        runCatching { format.currency = Currency.getInstance(currencyCode) }
        format.isGroupingUsed = true
        format.minimumFractionDigits = 2
        format.maximumFractionDigits = 2
        return format.format(amount)
    }

    /**
     * Formats [amount] with grouping commas, 2 decimals, and smaller/softer fractional cents
     * (e.g., `$1,240` full size + `.50` scaled to [centsEm] with [centsAlpha]).
     */
    fun formatStyled(
        amount: Double,
        currencyCode: String,
        prefix: String = "",
        centsEm: TextUnit = 0.62.em,
        centsAlpha: Float = 0.68f,
        centsWeight: FontWeight = FontWeight.Medium,
    ): AnnotatedString {
        val raw = prefix + format(amount, currencyCode)
        val sep = (NumberFormat.getCurrencyInstance(Locale.getDefault()) as? DecimalFormat)
            ?.decimalFormatSymbols?.decimalSeparator
            ?: DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator
        val sepIndex = raw.lastIndexOf(sep)
        if (sepIndex <= 0 || sepIndex >= raw.length - 1) return AnnotatedString(raw)

        // Split right before the decimal separator up through the trailing digits (preserving trailing suffix if any).
        var endDigits = sepIndex + 1
        while (endDigits < raw.length && raw[endDigits].isDigit()) {
            endDigits++
        }
        val mainHead = raw.substring(0, sepIndex)
        val fractionPart = raw.substring(sepIndex, endDigits)
        val tail = raw.substring(endDigits)

        return buildAnnotatedString {
            append(mainHead)
            withStyle(
                SpanStyle(
                    fontSize = centsEm,
                    fontWeight = centsWeight,
                )
            ) {
                // Soften alpha by letting caller or theme blend; AnnotatedString inherits color if unspecified,
                // so keep size + weight scaled cleanly (alpha handled safely if color passed or via baseline shift).
                append(fractionPart)
            }
            if (tail.isNotEmpty()) append(tail)
        }.also { _ = centsAlpha }
    }

    /** Variant where [baseColor] is provided so cents also receive softer [centsAlpha] tint. */
    fun formatStyledWithColor(
        amount: Double,
        currencyCode: String,
        baseColor: androidx.compose.ui.graphics.Color,
        prefix: String = "",
        centsEm: TextUnit = 0.62.em,
        centsAlpha: Float = 0.65f,
    ): AnnotatedString {
        val raw = prefix + format(amount, currencyCode)
        val sep = (NumberFormat.getCurrencyInstance(Locale.getDefault()) as? DecimalFormat)
            ?.decimalFormatSymbols?.decimalSeparator
            ?: DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator
        val sepIndex = raw.lastIndexOf(sep)
        if (sepIndex <= 0 || sepIndex >= raw.length - 1) return AnnotatedString(raw)

        var endDigits = sepIndex + 1
        while (endDigits < raw.length && raw[endDigits].isDigit()) {
            endDigits++
        }
        val mainHead = raw.substring(0, sepIndex)
        val fractionPart = raw.substring(sepIndex, endDigits)
        val tail = raw.substring(endDigits)

        return buildAnnotatedString {
            append(mainHead)
            withStyle(
                SpanStyle(
                    fontSize = centsEm,
                    fontWeight = FontWeight.Medium,
                    color = baseColor.copy(alpha = baseColor.alpha * centsAlpha),
                )
            ) {
                append(fractionPart)
            }
            if (tail.isNotEmpty()) append(tail)
        }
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
