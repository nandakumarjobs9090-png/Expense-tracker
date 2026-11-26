package com.innout.app.shake

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.innout.app.R
import com.innout.app.data.SettingsStore
import com.innout.app.workers.DailyReminderScheduler
import com.innout.app.workers.RecurringWorker

/**
 * Restarts [ShakeService] and reschedules recurring/reminder workers after reboot.
 *
 * On Android 15 (API 35), starting a `specialUse` foreground service from `BOOT_COMPLETED` requires an
 * active background exemption (such as the battery-optimisation exemption requested during setup). If
 * the system still rejects the start (e.g., exemption was revoked), we fall back to a tap-to-resume
 * notification instead of crashing.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        RecurringWorker.ensureScheduled(context)
        DailyReminderScheduler.resyncFromSettings(context)

        if (!SettingsStore.readShakeEnabled(context)) return
        if (!Settings.canDrawOverlays(context)) return

        try {
            ShakeService.start(context)
        } catch (_: Exception) {
            postFallbackResumeNotification(context)
        }
    }

    private fun postFallbackResumeNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ShakeService.ensureChannel(context, manager)

        val startPendingIntent = PendingIntent.getForegroundService(
            context,
            0,
            Intent(context, ShakeService::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, ShakeService.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_add)
            .setContentTitle(context.getString(R.string.shake_channel_name))
            .setContentText("Tap to resume shake detection after reboot")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(startPendingIntent)
            .build()

        manager.notify(FALLBACK_NOTIFICATION_ID, notification)
    }

    companion object {
        private const val FALLBACK_NOTIFICATION_ID = 1002
    }
}
