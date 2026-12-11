package com.innout.app.capture

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import com.innout.app.QuickAddActivity
import com.innout.app.data.InNOutRepository
import com.innout.app.data.PaymentMethod
import com.innout.app.data.PendingSmsCapture
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import com.innout.app.notifications.NotificationHelper
import com.innout.app.smart.ParsedTransactionInput
import java.util.UUID

/**
 * Shared handler for SMS and notification captures: saves directly when Debit/Credit card is known
 * (or not applicable), otherwise queues a pending review item, posts a prompt notification, and
 * pops up the Island UI over other apps when overlay permission is granted.
 */
object CapturedTransactionDispatcher {

    private const val DUPLICATE_WINDOW_MS = 90_000L

    suspend fun handleParsed(
        context: Context,
        repo: InNOutRepository,
        parsed: ParsedTransactionInput,
        sender: String?,
        rawMessage: String,
        sourceLabel: String,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        val appContext = context.applicationContext
        val settings = repo.settings
        val catalog = settings.catalog.value
        val categoryId = parsed.categoryId
            ?: catalog.preferredCategoryId(settings.defaultCategoryId.value)
        val categoryName = catalog.category(categoryId).displayName
        val currencyCode = settings.currency.value

        // Skip near-simultaneous duplicate alerts (e.g., bank SMS + UPI notification for same spend).
        val existingRecent = repo.currentTransactions().any { existing ->
            existing.type == parsed.type &&
                kotlin.math.abs(existing.amount - parsed.amount) < 0.01 &&
                kotlin.math.abs(existing.dateMillis - timestampMillis) <= DUPLICATE_WINDOW_MS
        }
        val pendingRecent = settings.pendingSmsCaptures.value.any { pending ->
            pending.typeKey == parsed.type.key &&
                kotlin.math.abs(pending.amount - parsed.amount) < 0.01 &&
                kotlin.math.abs(pending.timestampMillis - timestampMillis) <= DUPLICATE_WINDOW_MS
        }
        if (existingRecent || pendingRecent) return

        val needsCardPrompt = parsed.type == TransactionType.EXPENSE &&
            parsed.paymentMethod == null &&
            settings.promptUnknownCardFromSms.value

        if (needsCardPrompt) {
            val capture = PendingSmsCapture(
                id = UUID.randomUUID().toString(),
                amount = parsed.amount,
                title = parsed.title,
                typeKey = parsed.type.key,
                categoryId = categoryId,
                sender = sender?.trim()?.takeIf { it.isNotEmpty() },
                rawMessage = rawMessage.trim(),
                cardLast4 = parsed.cardLast4,
                cardRuleKey = parsed.cardRuleKey,
                timestampMillis = timestampMillis,
                sourceLabel = sourceLabel,
            )
            settings.addPendingSmsCapture(capture)
            NotificationHelper.postNeedsCardClassification(
                context = appContext,
                capture = capture,
                categoryName = categoryName,
                currencyCode = currencyCode,
            )

            val interactive = runCatching {
                appContext.getSystemService(PowerManager::class.java)?.isInteractive == true
            }.getOrDefault(false)

            if (Settings.canDrawOverlays(appContext) && interactive) {
                runCatching {
                    appContext.startActivity(buildQuickAddIntent(appContext, capture))
                }
            }
            return
        }

        val resolvedMethod = parsed.paymentMethod ?: PaymentMethod.UNSPECIFIED
        val tx = Transaction(
            id = UUID.randomUUID().toString(),
            title = parsed.title,
            amount = parsed.amount,
            dateMillis = timestampMillis,
            categoryId = categoryId,
            type = parsed.type,
            notes = "Auto-captured from $sourceLabel",
            paymentMethod = resolvedMethod,
            cardLast4 = parsed.cardLast4,
        )
        settings.setLastQuickTransactionId(tx.id)
        repo.save(tx)
        NotificationHelper.postCapturedTransaction(
            context = appContext,
            tx = tx,
            categoryName = categoryName,
            currencyCode = currencyCode,
            sourceLabel = sourceLabel,
        )
    }

    fun buildQuickAddIntent(context: Context, capture: PendingSmsCapture): Intent =
        Intent(context, QuickAddActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(QuickAddActivity.EXTRA_PENDING_CAPTURE_ID, capture.id)
            putExtra(QuickAddActivity.EXTRA_PREFILL_AMOUNT, capture.amount)
            putExtra(QuickAddActivity.EXTRA_PREFILL_TITLE, capture.title)
            putExtra(QuickAddActivity.EXTRA_PREFILL_TYPE, capture.typeKey)
            capture.categoryId?.let { putExtra(QuickAddActivity.EXTRA_CATEGORY_ID, it) }
            capture.cardLast4?.let { putExtra(QuickAddActivity.EXTRA_CARD_LAST4, it) }
            capture.cardRuleKey?.let { putExtra(QuickAddActivity.EXTRA_CARD_RULE_KEY, it) }
            capture.sender?.let { putExtra(QuickAddActivity.EXTRA_SMS_SENDER, it) }
            putExtra(QuickAddActivity.EXTRA_SMS_BODY, capture.rawMessage)
            putExtra(QuickAddActivity.EXTRA_SOURCE_LABEL, capture.sourceLabel)
            putExtra(QuickAddActivity.EXTRA_NEEDS_PAYMENT_METHOD, true)
        }
}
