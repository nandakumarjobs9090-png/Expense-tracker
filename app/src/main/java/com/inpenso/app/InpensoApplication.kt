package com.inpenso.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class InpensoApplication : Application() {
    /** Application-wide scope so saves from QuickAddActivity complete after the activity finishes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
