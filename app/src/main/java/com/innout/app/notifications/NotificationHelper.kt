package com.innout.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.innout.app.MainActivity
import com.innout.app.QuickAddActivity
import com.innout.app.R
import com.innout.app.capture.CapturedTransactionDispatcher
import com.innout.app.data.BudgetAlert
import com.innout.app.data.BudgetAlertLevel
import com.innout.app.data.PaymentMethod
import com.innout.app.data.PendingSmsCapture
import com.innout.app.data.Transaction
import com.innout.app.util.Money

object NotificationHelper {

    private const val CHANNEL_ID = "innout_alerts"
    private const val CHANNEL_NAME = "Budgets, Recurring & Reminders"
    private const val PROMPT_CHANNEL_ID = "innout_sms_prompt"
    private const val PROMPT_CHANNEL_NAME = "Card Classification Prompts"
    private const val DAILY_REMINDER_ID = 2001

    private fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun manager(context: Context): NotificationManager? {
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return null
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        mgr.createNotificationChannel(channel)
        return mgr
    }

    private fun promptManager(context: Context): NotificationManager? {
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return null
        val channel = NotificationChannel(
            PROMPT_CHANNEL_ID,
            PROMPT_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        )
        mgr.createNotificationChannel(channel)
        return mgr
    }

    fun postBudgetAlert(context: Context, alert: BudgetAlert, currencyCode: String) {
        if (!canPost(context)) return
        val mgr = manager(context) ?: return

        val title = when (alert.level) {
            BudgetAlertLevel.WARNING_80 -> "${alert.label} reached 80%"
            BudgetAlertLevel.EXCEEDED_100 -> "${alert.label} reached 100%"
        }
        val body = "${Money.format(alert.spent, currencyCode)} spent of ${Money.format(alert.limit, currencyCode)}."

        val openApp = PendingIntent.getActivity(
            context,
            alert.keysToRecord.hashCode(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_add)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        mgr.notify(alert.keysToRecord.hashCode(), notification)
    }

    fun postRecurringAdded(context: Context, tx: Transaction, currencyCode: String) {
        if (!canPost(context)) return
        val mgr = manager(context) ?: return

        val openApp = PendingIntent.getActivity(
            context,
            tx.id.hashCode(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_add)
            .setContentTitle("Recurring ${tx.type.displayName.lowercase()} added")
            .setContentText("${tx.title} · ${Money.format(tx.amount, currencyCode)}")
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        mgr.notify(tx.id.hashCode(), notification)
    }

    fun postDailyReminder(context: Context) {
        if (!canPost(context)) return
        val mgr = manager(context) ?: return

        val quickAddIntent = PendingIntent.getActivity(
            context,
            DAILY_REMINDER_ID,
            Intent(context, QuickAddActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_add)
            .setContentTitle("Log today's expenses?")
            .setContentText("You haven't recorded any transactions today. Tap to add one.")
            .setAutoCancel(true)
            .setContentIntent(quickAddIntent)
            .build()

        mgr.notify(DAILY_REMINDER_ID, notification)
    }

    fun postCapturedTransaction(
        context: Context,
        tx: Transaction,
        categoryName: String,
        currencyCode: String,
        sourceLabel: String,
    ) {
        if (!canPost(context)) return
        val mgr = manager(context) ?: return

        val editIntent = Intent(context, QuickAddActivity::class.java)
            .putExtra(QuickAddActivity.EXTRA_EDIT_TRANSACTION_ID, tx.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val pendingIntent = PendingIntent.getActivity(
            context,
            tx.id.hashCode(),
            editIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val methodTag = if (tx.paymentMethod != PaymentMethod.UNSPECIFIED) {
            " · ${tx.paymentMethod.displayName}"
        } else ""

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_add)
            .setContentTitle("Captured from $sourceLabel · $categoryName$methodTag")
            .setContentText("${tx.title} · ${Money.format(tx.amount, currencyCode)} (tap to edit or undo)")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        mgr.notify(tx.id.hashCode(), notification)
    }

    fun postNeedsCardClassification(
        context: Context,
        capture: PendingSmsCapture,
        categoryName: String,
        currencyCode: String,
    ) {
        if (!canPost(context)) return
        val mgr = promptManager(context) ?: return

        val promptIntent = CapturedTransactionDispatcher.buildQuickAddIntent(context, capture)
        val pendingIntent = PendingIntent.getActivity(
            context,
            capture.id.hashCode(),
            promptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val cardHint = capture.cardLast4?.let { "Card ••$it" } ?: "Debit or Credit Card?"
        val notification = NotificationCompat.Builder(context, PROMPT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_add)
            .setContentTitle("$cardHint · ${Money.format(capture.amount, currencyCode)}")
            .setContentText("${capture.title} ($categoryName) from ${capture.sourceLabel} — tap to confirm")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        mgr.notify(capture.id.hashCode(), notification)
    }

    fun cancelPendingCaptureNotification(context: Context, captureId: String?) {
        if (captureId.isNullOrBlank()) return
        context.getSystemService(NotificationManager::class.java)?.cancel(captureId.hashCode())
    }
}
