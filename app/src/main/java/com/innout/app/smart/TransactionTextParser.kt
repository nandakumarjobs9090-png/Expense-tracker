package com.innout.app.smart

import com.innout.app.data.CategoryCatalog
import com.innout.app.data.PaymentMethod
import com.innout.app.data.TransactionType

data class ParsedTransactionInput(
    val amount: Double,
    val title: String,
    val type: TransactionType,
    val categoryId: String?,
    val paymentMethod: PaymentMethod? = null,
    val cardLast4: String? = null,
    val cardRuleKey: String? = null,
)

/**
 * Pure-Kotlin parser for payment notifications, bank/UPI SMS, voice transcripts, shared text, and
 * receipt OCR output.
 */
object TransactionTextParser {

    private val ignoreSmsOrNotifSignals = listOf(
        "otp", "one time password", "one-time password", "verification code", "do not share",
        "declined", "failed", "unsuccessful", "insufficient", "due reminder", "payment due",
        "bill generated", "cashback up to", "win up to", "offer", "promo code",
    )

    private val incomeSignals = listOf(
        "credited", "received", "deposited", "refund", "cashback received", "salary", "income",
        "earned", "got paid",
    )

    private val expenseSignals = listOf(
        "debited", "spent", "paid", "sent", "withdrawn", "purchase", "purchased", "charged",
        "deducted", "bought", "order",
    )

    private val currencyAmountRegex = Regex(
        """(?:rs\.?|inr|₹|\$|usd|eur|€|gbp|£)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE,
    )

    private val trailingCurrencyAmountRegex = Regex(
        """([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(?:rs\.?|inr|₹|\$|usd|eur|€|gbp|£)""",
        RegexOption.IGNORE_CASE,
    )

    private val plainNumberRegex = Regex("""\b([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\b""")

    private val merchantConnectorRegex = Regex(
        """\b(?:at|to|via|from|on|towards|for|info[:\s]+|vpa[:\s]+)\s+([A-Za-z0-9][A-Za-z0-9 &._'/-]{0,40}?)(?=\s+(?:at|to|via|from|on|towards|for|ref|avl|bal|upi|dated|if)\b|[.,;\n]|$)""",
        RegexOption.IGNORE_CASE,
    )

    private val genericAccountPrefixRegex = Regex(
        """^(?:a/c|ac|acct|account|your\s+a/c|your\s+ac|your\s+account|my\s+account|card|xx\d+|x+\d+)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val cardLast4ContextualRegex = Regex(
        """(?:a/c|ac|acct|account|card|ending(?:\s+with|\s+in)?|no\.?|xx+|x{2,}|\*{2,}|\.\.)\s*[-:.#xX*]*\s*(\d{4})\b""",
        RegexOption.IGNORE_CASE,
    )

    private val maskedDigitsRegex = Regex("""(?:[xX*•]{2,}|\.{2,})(\d{4})\b""")

    private val explicitCreditCardPatterns = listOf(
        Regex("""\bcredit\s*card\b""", RegexOption.IGNORE_CASE),
        Regex("""\bcr\.?\s*card\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:cc)\s*(?:xx|\*\*|x*\d{4}|ending|spent|txn|limit)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:avl|available)\.?\s*(?:cr\.?\s*)?(?:credit\s*)?limit\b""", RegexOption.IGNORE_CASE),
        Regex("""\bcredit\s*limit\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:amex|american\s*express|diners\s*club|sbi\s*card|rupay\s*credit)\b""", RegexOption.IGNORE_CASE),
    )

    private val explicitDebitCardPatterns = listOf(
        Regex("""\bdebit\s*card\b""", RegexOption.IGNORE_CASE),
        Regex("""\bdr\.?\s*card\b""", RegexOption.IGNORE_CASE),
        Regex("""\batm\s*(?:card|withdrawal|wdl)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bdebit\s*cum\s*atm\b""", RegexOption.IGNORE_CASE),
        Regex("""\bdebited\s+(?:via|through|using)\s+debit\b""", RegexOption.IGNORE_CASE),
    )

    fun parseNotificationOrSms(
        text: String,
        sender: String? = null,
        learnedRules: Map<String, String> = emptyMap(),
        learnedPaymentRules: Map<String, String> = emptyMap(),
        catalog: CategoryCatalog = CategoryCatalog(CategoryCatalog.initialState()),
    ): ParsedTransactionInput? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase()

        if (ignoreSmsOrNotifSignals.any { lower.contains(it) }) return null

        val isIncome = incomeSignals.any { lower.contains(it) }
        val isExpense = expenseSignals.any { lower.contains(it) }
        if (!isIncome && !isExpense) return null

        val amount = extractCurrencyAmount(cleaned) ?: return null
        if (amount <= 0.0) return null

        val type = if (isIncome && !isExpense) TransactionType.INCOME else TransactionType.EXPENSE
        val merchant = extractMerchant(cleaned, sender)
        val categoryId = AutoCategorizer.suggestCategoryId("$merchant $cleaned", learnedRules, catalog)
        val title = merchant.ifBlank {
            categoryId?.let { catalog.category(it).displayName } ?: type.displayName
        }

        val cardLast4 = extractCardLast4(cleaned)
        val cardRuleKey = buildCardRuleKey(cardLast4, sender, merchant)
        val paymentMethod = detectPaymentMethod(
            text = cleaned,
            sender = sender,
            cardLast4 = cardLast4,
            cardRuleKey = cardRuleKey,
            merchant = merchant,
            learnedPaymentRules = learnedPaymentRules,
        )

        return ParsedTransactionInput(
            amount = amount,
            title = title,
            type = type,
            categoryId = categoryId,
            paymentMethod = paymentMethod,
            cardLast4 = cardLast4,
            cardRuleKey = cardRuleKey,
        )
    }

    fun parseVoiceOrSharedText(
        text: String,
        learnedRules: Map<String, String> = emptyMap(),
        catalog: CategoryCatalog = CategoryCatalog(CategoryCatalog.initialState()),
    ): ParsedTransactionInput? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase()

        val amount = extractCurrencyAmount(cleaned)
            ?: plainNumberRegex.find(cleaned)?.groupValues?.getOrNull(1)
                ?.replace(",", "")?.toDoubleOrNull()
            ?: return null
        if (amount <= 0.0) return null

        val type = if (incomeSignals.any { lower.contains(it) }) {
            TransactionType.INCOME
        } else {
            TransactionType.EXPENSE
        }

        val categoryId = AutoCategorizer.suggestCategoryId(cleaned, learnedRules, catalog)
        val merchant = extractMerchant(cleaned, null)
            .ifBlank {
                cleaned
                    .replace(currencyAmountRegex, " ")
                    .replace(plainNumberRegex, " ")
                    .replace(Regex("""\b(spent|paid|received|earned|got|on|at|for|to|from|in)\b""", RegexOption.IGNORE_CASE), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .take(40)
            }
        val title = merchant.ifBlank {
            categoryId?.let { catalog.category(it).displayName } ?: type.displayName
        }

        return ParsedTransactionInput(
            amount = amount,
            title = title,
            type = type,
            categoryId = categoryId,
        )
    }

    fun parseReceiptText(
        ocrText: String,
        learnedRules: Map<String, String> = emptyMap(),
        catalog: CategoryCatalog = CategoryCatalog(CategoryCatalog.initialState()),
    ): ParsedTransactionInput? {
        val lines = ocrText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        val totalKeywords = listOf("grand total", "total amount", "net amount", "amount due", "payable", "total")
        val totalAmounts = mutableListOf<Double>()
        for (line in lines) {
            val lower = line.lowercase()
            if (totalKeywords.any { lower.contains(it) } && !lower.contains("subtotal")) {
                extractAnyAmount(line)?.let(totalAmounts::add)
            }
        }

        val amount = totalAmounts.maxOrNull()
            ?: lines.mapNotNull { extractCurrencyAmount(it) }.maxOrNull()
            ?: lines.mapNotNull { extractAnyAmount(it) }.maxOrNull()
            ?: return null
        if (amount <= 0.0) return null

        val merchantLine = lines.firstOrNull { line ->
            val lower = line.lowercase()
            line.any { it.isLetter() } &&
                !lower.contains("receipt") &&
                !lower.contains("invoice") &&
                !lower.contains("gst") &&
                !lower.contains("tax") &&
                !lower.contains("phone") &&
                !lower.contains("tel:")
        }.orEmpty().take(40)

        val categoryId = AutoCategorizer.suggestCategoryId("$merchantLine $ocrText", learnedRules, catalog)
        val title = merchantLine.ifBlank {
            categoryId?.let { catalog.category(it).displayName } ?: "Receipt"
        }

        return ParsedTransactionInput(
            amount = amount,
            title = title,
            type = TransactionType.EXPENSE,
            categoryId = categoryId,
        )
    }

    private fun extractCurrencyAmount(text: String): Double? {
        currencyAmountRegex.find(text)?.groupValues?.getOrNull(1)
            ?.replace(",", "")?.toDoubleOrNull()?.let { return it }
        trailingCurrencyAmountRegex.find(text)?.groupValues?.getOrNull(1)
            ?.replace(",", "")?.toDoubleOrNull()?.let { return it }
        return null
    }

    private fun extractAnyAmount(text: String): Double? =
        extractCurrencyAmount(text) ?: plainNumberRegex.findAll(text)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .filter { it > 0.0 && it < 10_000_000.0 }
            .maxOrNull()

    private fun extractMerchant(text: String, sender: String?): String {
        val candidates = merchantConnectorRegex.findAll(text)
            .map { match ->
                match.groupValues[1]
                    .trim()
                    .trimEnd('.', ',', '-', ':')
            }
            .filter { candidate ->
                candidate.length >= 2 &&
                    !genericAccountPrefixRegex.containsMatchIn(candidate) &&
                    !candidate.matches(Regex("""\d{1,2}[-/]\d{1,2}[-/]\d{2,4}"""))
            }
            .toList()
        candidates.firstOrNull()?.let { return it.take(40) }
        return sender?.trim()?.take(30).orEmpty()
    }

    fun extractCardLast4(text: String): String? {
        maskedDigitsRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it }
        cardLast4ContextualRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    fun buildCardRuleKey(cardLast4: String?, sender: String?, merchant: String?): String? {
        if (!cardLast4.isNullOrBlank()) return "card:$cardLast4"
        val normalizedSender = sender?.lowercase()?.replace(Regex("[^a-z0-9]"), "").orEmpty()
        if (normalizedSender.length >= 3 && normalizedSender.any { it.isLetter() }) {
            return "sender:$normalizedSender"
        }
        val merchantKey = merchant?.let { AutoCategorizer.extractMerchantKey(it) }
        if (!merchantKey.isNullOrBlank()) return "merchant:$merchantKey"
        return null
    }

    private fun detectPaymentMethod(
        text: String,
        sender: String?,
        cardLast4: String?,
        cardRuleKey: String?,
        merchant: String,
        learnedPaymentRules: Map<String, String>,
    ): PaymentMethod? {
        val combined = listOfNotNull(sender, text).joinToString(" ")
        val isExplicitCredit = explicitCreditCardPatterns.any { it.containsMatchIn(combined) }
        val isExplicitDebit = explicitDebitCardPatterns.any { it.containsMatchIn(combined) }
        if (isExplicitCredit && !isExplicitDebit) return PaymentMethod.CREDIT_CARD
        if (isExplicitDebit && !isExplicitCredit) return PaymentMethod.DEBIT_CARD

        val candidateKeys = buildList {
            if (!cardLast4.isNullOrBlank()) add("card:$cardLast4")
            if (!cardRuleKey.isNullOrBlank()) add(cardRuleKey)
            val normSender = sender?.lowercase()?.replace(Regex("[^a-z0-9]"), "").orEmpty()
            if (normSender.length >= 3 && normSender.any { it.isLetter() }) add("sender:$normSender")
            AutoCategorizer.extractMerchantKey(merchant)?.let { add("merchant:$it") }
        }.distinct()

        for (key in candidateKeys) {
            val mapped = learnedPaymentRules[key]?.let { PaymentMethod.fromKey(it) }
            if (mapped == PaymentMethod.DEBIT_CARD || mapped == PaymentMethod.CREDIT_CARD) {
                return mapped
            }
        }
        return null
    }
}
