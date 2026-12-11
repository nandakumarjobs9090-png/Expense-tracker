package com.innout.app.capture

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.innout.app.InNOutApplication
import com.innout.app.data.InNOutRepository
import com.innout.app.smart.TransactionTextParser
import kotlinx.coroutines.launch

/**
 * Opt-in NotificationListenerService that captures payment & bank notifications when enabled
 * in Settings.
 */
class PaymentNotificationListener : NotificationListenerService() {

    private val recentFingerprints = LinkedHashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName == packageName) return

        val repo = InNOutRepository.get(this)
        val settings = repo.settings
        if (!settings.autoCaptureNotificationsEnabled.value) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        val combined = listOf(title, body).filter { it.isNotBlank() }.joinToString(" ")
        if (combined.isBlank()) return

        val parsed = TransactionTextParser.parseNotificationOrSms(
            text = combined,
            sender = title,
            learnedRules = settings.learnedCategoryRules.value,
            learnedPaymentRules = settings.learnedPaymentMethodRules.value,
            catalog = settings.catalog.value,
        ) ?: return

        val fingerprint = "${parsed.type.key}:${parsed.amount}:${parsed.title.lowercase()}"
        val now = System.currentTimeMillis()
        synchronized(recentFingerprints) {
            val prev = recentFingerprints[fingerprint]
            if (prev != null && now - prev < DEDUP_WINDOW_MS) return
            recentFingerprints[fingerprint] = now
            if (recentFingerprints.size > 30) {
                val oldestKey = recentFingerprints.entries.firstOrNull()?.key
                if (oldestKey != null) recentFingerprints.remove(oldestKey)
            }
        }

        val appScope = (applicationContext as? InNOutApplication)?.appScope ?: return
        appScope.launch {
            CapturedTransactionDispatcher.handleParsed(
                context = this@PaymentNotificationListener,
                repo = repo,
                parsed = parsed,
                sender = title.ifBlank { null },
                rawMessage = body.ifBlank { combined },
                sourceLabel = "notification",
                timestampMillis = now,
            )
        }
    }

    companion object {
        private const val DEDUP_WINDOW_MS = 60_000L
    }
}
