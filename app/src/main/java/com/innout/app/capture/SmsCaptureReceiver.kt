package com.innout.app.capture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.innout.app.InNOutApplication
import com.innout.app.data.InNOutRepository
import com.innout.app.data.SettingsStore
import com.innout.app.smart.TransactionTextParser
import kotlinx.coroutines.launch

/** Opt-in SMS receiver that captures bank/UPI credit and debit alerts on-device. */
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
        val parsed = TransactionTextParser.parseNotificationOrSms(
            text = fullBody,
            sender = sender,
            learnedRules = settings.learnedCategoryRules.value,
            learnedPaymentRules = settings.learnedPaymentMethodRules.value,
            catalog = settings.catalog.value,
        ) ?: return

        val appScope = (context.applicationContext as? InNOutApplication)?.appScope ?: return
        val pending = goAsync()
        appScope.launch {
            try {
                CapturedTransactionDispatcher.handleParsed(
                    context = context,
                    repo = repo,
                    parsed = parsed,
                    sender = sender,
                    rawMessage = fullBody,
                    sourceLabel = "SMS",
                )
            } finally {
                pending.finish()
            }
        }
    }
}
