package com.innout.app.capture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.innout.app.InNOutApplication
import com.innout.app.data.BuiltInCategory
import com.innout.app.data.InNOutRepository
import com.innout.app.data.SettingsStore
import com.innout.app.data.Transaction
import com.innout.app.notifications.NotificationHelper
import com.innout.app.smart.TransactionTextParser
import kotlinx.coroutines.launch
import java.util.UUID

/** Opt-in SMS receiver that auto-captures bank/UPI credit and debit alerts when enabled. */
class SmsCaptureReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!SettingsStore.readAutoCaptureSmsEnabled(context)) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val sender = messages.firstOrNull()?.displayOriginatingAddress
        val fullBody = messages.joinToString(" ") { it.messageBody.orEmpty() }
        if (fullBody.isBlank()) return

        val repo = InNOutRepository.get(context)
        val settings = repo.settings
        val catalog = settings.catalog.value
        val parsed = TransactionTextParser.parseNotificationOrSms(
            text = fullBody,
            sender = sender,
            learnedRules = settings.learnedCategoryRules.value,
            catalog = catalog,
        ) ?: return

        val categoryId = parsed.categoryId
            ?: catalog.preferredCategoryId(settings.defaultCategoryId.value)
            ?: BuiltInCategory.OTHERS.categoryId

        val tx = Transaction(
            id = UUID.randomUUID().toString(),
            title = parsed.title,
            amount = parsed.amount,
            dateMillis = System.currentTimeMillis(),
            categoryId = categoryId,
            type = parsed.type,
            notes = "Auto-captured from SMS",
        )

        settings.setLastQuickTransactionId(tx.id)
        val appScope = (context.applicationContext as? InNOutApplication)?.appScope ?: return
        val pending = goAsync()
        appScope.launch {
            try {
                repo.save(tx)
                NotificationHelper.postCapturedTransaction(
                    context = context.applicationContext,
                    tx = tx,
                    categoryName = catalog.category(categoryId).displayName,
                    currencyCode = settings.currency.value,
                    sourceLabel = "SMS",
                )
            } finally {
                pending.finish()
            }
        }
    }
}
