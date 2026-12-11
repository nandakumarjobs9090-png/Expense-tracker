package com.innout.app.capture

import android.content.Context
import android.net.Uri
import com.innout.app.data.InNOutRepository
import com.innout.app.data.PaymentMethod
import com.innout.app.data.PendingSmsCapture
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import com.innout.app.smart.TransactionTextParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

data class SmsInboxScanResult(
    val importedCount: Int,
    val queuedForReviewCount: Int,
)

/**
 * On-demand scanner for recent inbox SMS messages (last 30 days) so users can backfill
 * bank/card transactions and classify unknown cards via the Island review pill.
 */
object SmsInboxScanner {

    private const val LOOKBACK_DAYS_MS = 30L * 24L * 3_600_000L
    private const val DEDUP_WINDOW_MS = 120_000L

    suspend fun scanRecent(context: Context, repo: InNOutRepository): SmsInboxScanResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val settings = repo.settings
        val catalog = settings.catalog.value
        val learnedCategory = settings.learnedCategoryRules.value
        val learnedPayment = settings.learnedPaymentMethodRules.value
        val defaultCategory = settings.defaultCategoryId.value

        val existing = repo.currentTransactions().toMutableList()
        val pending = settings.pendingSmsCaptures.value.toMutableList()
        val cutoffMillis = System.currentTimeMillis() - LOOKBACK_DAYS_MS

        var importedCount = 0
        var queuedCount = 0

        val cursor = appContext.contentResolver.query(
            Uri.parse("content://sms/inbox"),
            arrayOf("address", "body", "date"),
            "date >= ?",
            arrayOf(cutoffMillis.toString()),
            "date DESC",
        ) ?: return@withContext SmsInboxScanResult(0, 0)

        cursor.use { c ->
            val addrIdx = c.getColumnIndex("address")
            val bodyIdx = c.getColumnIndex("body")
            val dateIdx = c.getColumnIndex("date")
            if (addrIdx < 0 || bodyIdx < 0 || dateIdx < 0) return@use

            while (c.moveToNext()) {
                val sender = c.getString(addrIdx)
                val body = c.getString(bodyIdx).orEmpty()
                val dateMillis = c.getLong(dateIdx)
                if (body.isBlank()) continue

                val parsed = TransactionTextParser.parseNotificationOrSms(
                    text = body,
                    sender = sender,
                    learnedRules = learnedCategory,
                    learnedPaymentRules = learnedPayment,
                    catalog = catalog,
                ) ?: continue

                val dupTx = existing.any { tx ->
                    tx.type == parsed.type &&
                        abs(tx.amount - parsed.amount) < 0.01 &&
                        abs(tx.dateMillis - dateMillis) <= DEDUP_WINDOW_MS
                }
                val dupPending = pending.any { p ->
                    p.typeKey == parsed.type.key &&
                        abs(p.amount - parsed.amount) < 0.01 &&
                        abs(p.timestampMillis - dateMillis) <= DEDUP_WINDOW_MS
                }
                if (dupTx || dupPending) continue

                val categoryId = parsed.categoryId ?: catalog.preferredCategoryId(defaultCategory)
                if (parsed.type == TransactionType.EXPENSE &&
                    parsed.paymentMethod == null &&
                    settings.promptUnknownCardFromSms.value
                ) {
                    val capture = PendingSmsCapture(
                        id = UUID.randomUUID().toString(),
                        amount = parsed.amount,
                        title = parsed.title,
                        typeKey = parsed.type.key,
                        categoryId = categoryId,
                        sender = sender?.trim()?.takeIf { it.isNotEmpty() },
                        rawMessage = body.trim(),
                        cardLast4 = parsed.cardLast4,
                        cardRuleKey = parsed.cardRuleKey,
                        timestampMillis = dateMillis,
                        sourceLabel = "SMS",
                    )
                    settings.addPendingSmsCapture(capture)
                    pending.add(capture)
                    queuedCount++
                } else {
                    val tx = Transaction(
                        id = UUID.randomUUID().toString(),
                        title = parsed.title,
                        amount = parsed.amount,
                        dateMillis = dateMillis,
                        categoryId = categoryId,
                        type = parsed.type,
                        notes = "Imported from SMS",
                        paymentMethod = parsed.paymentMethod ?: PaymentMethod.UNSPECIFIED,
                        cardLast4 = parsed.cardLast4,
                    )
                    repo.save(tx)
                    existing.add(tx)
                    importedCount++
                }
            }
        }

        SmsInboxScanResult(importedCount = importedCount, queuedForReviewCount = queuedCount)
    }
}
