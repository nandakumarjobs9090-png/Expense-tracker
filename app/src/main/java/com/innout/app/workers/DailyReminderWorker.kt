package com.innout.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.innout.app.data.InNOutRepository
import com.innout.app.notifications.NotificationHelper
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = InNOutRepository.get(applicationContext)
        val settings = repo.settings
        if (!settings.dailyReminderEnabled.value) return Result.success()

        val today = LocalDate.now()
        val hasLoggedToday = repo.currentTransactions().any { it.localDate == today }
        if (!hasLoggedToday) {
            NotificationHelper.postDailyReminder(applicationContext)
        }

        DailyReminderScheduler.scheduleNext(
            context = applicationContext,
            hour = settings.dailyReminderHour.value,
            minute = settings.dailyReminderMinute.value,
            delayDaysIfPassed = 1L,
        )
        return Result.success()
    }
}

object DailyReminderScheduler {
    private const val UNIQUE_WORK_NAME = "innout_daily_evening_reminder"

    fun sync(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val manager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            manager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        scheduleNext(context, hour, minute, delayDaysIfPassed = 0L)
    }

    fun resyncFromSettings(context: Context) {
        val settings = InNOutRepository.get(context).settings
        sync(
            context = context,
            enabled = settings.dailyReminderEnabled.value,
            hour = settings.dailyReminderHour.value,
            minute = settings.dailyReminderMinute.value,
        )
    }

    internal fun scheduleNext(
        context: Context,
        hour: Int,
        minute: Int,
        delayDaysIfPassed: Long = 0L,
    ) {
        val now = LocalDateTime.now()
        var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, minute))
        if (delayDaysIfPassed > 0L || !target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val delayMillis = Duration.between(now, target).toMillis().coerceAtLeast(60_000L)
        val request = OneTimeWorkRequestBuilder<DailyReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
