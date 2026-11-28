package com.innout.app

import android.app.Application
import com.innout.app.data.InNOutRepository
import com.innout.app.shake.ShakeService
import com.innout.app.workers.DailyReminderScheduler
import com.innout.app.workers.RecurringWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class InNOutApplication : Application() {
    /** Application-wide scope so saves from QuickAddActivity complete after the activity finishes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        RecurringWorker.ensureScheduled(this)
        DailyReminderScheduler.resyncFromSettings(this)
        ShakeService.ensureRunningIfEnabled(this)
        appScope.launch {
            InNOutRepository.get(this@InNOutApplication).processDueRecurring()
        }
    }
}
