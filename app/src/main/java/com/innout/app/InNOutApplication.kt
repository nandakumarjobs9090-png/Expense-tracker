package com.innout.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class InNOutApplication : Application() {
    /** Application-wide scope so saves from QuickAddActivity complete after the activity finishes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
