package com.innout.app.capture

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.innout.app.InNOutApplication
import com.innout.app.data.BuiltInCategory
import com.innout.app.data.InNOutRepository
import com.innout.app.data.Transaction
import com.innout.app.notifications.NotificationHelper
import com.innout.app.smart.TransactionTextParser
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Opt-in NotificationListenerService that auto-captures payment & bank notifications when enabled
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

        val catalog = settings.catalog.value
        val parsed = TransactionTextParser.parseNotificationOrSms(
            text = combined,
            sender = title,
            learnedRules = settings.learnedCategoryRules.value,
            catalog = catalog,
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

        val categoryId = parsed.categoryId
            ?: catalog.preferredCategoryId(settings.defaultCategoryId.value)
            ?: BuiltInCategory.OTHERS.categoryId

        val tx = Transaction(
            id = UUID.randomUUID().toString(),
            title = parsed.title,
            amount = parsed.amount,
            dateMillis = now,
            categoryId = categoryId,
            type = parsed.type,
            notes = "Auto-captured from notification",
        )

        settings.setLastQuickTransactionId(tx.id)
        val appScope = (applicationContext as? InNOutApplication)?.appScope ?: return
        appScope.launch {
            repo.save(tx)
            NotificationHelper.postCapturedTransaction(
                context = applicationContext,
                tx = tx,
                categoryName = catalog.category(categoryId).displayName,
                currencyCode = settings.currency.value,
                sourceLabel = "notification",
            )
        }
    }

    companion object {
        private const val DEDUP_WINDOW_MS = 60_000L
    }
}
