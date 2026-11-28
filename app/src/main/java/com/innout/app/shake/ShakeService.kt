package com.innout.app.shake

import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import com.innout.app.data.SettingsStore
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.innout.app.MainActivity
import com.innout.app.QuickAddActivity
import com.innout.app.R
import com.innout.app.data.InNOutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground service (`specialUse`) that listens for shake gestures only while the screen is on and
 * unlocked, then opens [QuickAddActivity] over the current app.
 */
class ShakeService : Service(), SensorEventListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val detector = ShakeDetector()

    private lateinit var sensorManager: SensorManager
    private lateinit var powerManager: PowerManager
    private lateinit var keyguardManager: KeyguardManager
    private lateinit var notificationManager: NotificationManager

    private var accelerometer: Sensor? = null
    private var sensorRegistered = false
    private var screenOn = true
    private var pausedUntilMillis = 0L
    private var pauseJob: Job? = null
    private var resyncJob: Job? = null
    private var receiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> {
                    screenOn = true
                    updateSensorRegistration()
                    scheduleRegistrationResync()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn = false
                    resyncJob?.cancel()
                    updateSensorRegistration()
                }
                Intent.ACTION_USER_PRESENT -> {
                    screenOn = powerManager.isInteractive
                    updateSensorRegistration(forceUnlocked = true)
                    scheduleRegistrationResync()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(SensorManager::class.java)
        powerManager = getSystemService(PowerManager::class.java)
        keyguardManager = getSystemService(KeyguardManager::class.java)
        notificationManager = getSystemService(NotificationManager::class.java)
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        screenOn = powerManager.isInteractive

        ensureChannel(this, notificationManager)

        val settings = InNOutRepository.get(this).settings
        detector.sensitivity = settings.shakeSensitivity.value

        serviceScope.launch {
            settings.shakeSensitivity.collect { sensitivity ->
                detector.sensitivity = sensitivity
            }
        }
        serviceScope.launch {
            settings.shakeEnabled.collect { enabled ->
                if (!enabled) {
                    stopShakeService()
                } else {
                    updateSensorRegistration()
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val settings = InNOutRepository.get(this).settings
        if (!settings.shakeEnabled.value && intent?.action != ACTION_TURN_OFF) {
            promoteToForeground(isPaused = false)
            stopShakeService()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_PAUSE_ONE_HOUR -> {
                promoteToForeground(isPaused = true)
                pauseForOneHour()
            }
            ACTION_RESUME -> {
                pauseJob?.cancel()
                pausedUntilMillis = 0L
                promoteToForeground(isPaused = false)
                updateSensorRegistration()
            }
            ACTION_TURN_OFF -> {
                promoteToForeground(isPaused = false)
                settings.setShakeEnabled(false)
                stopShakeService()
                return START_NOT_STICKY
            }
            else -> {
                screenOn = powerManager.isInteractive
                promoteToForeground(isPaused = isPaused())
                updateSensorRegistration()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        resyncJob?.cancel()
        unregisterSensor()
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            receiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (!SettingsStore.readShakeEnabled(applicationContext) || !Settings.canDrawOverlays(applicationContext)) {
            return
        }
        val restartIntent = Intent(applicationContext, ShakeService::class.java)
        val pending = PendingIntent.getForegroundService(
            applicationContext,
            101,
            restartIntent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            val alarmManager = getSystemService(AlarmManager::class.java)
            alarmManager?.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 1_200L,
                pending,
            )
        }
        runCatching { start(applicationContext) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        if (!shouldListen()) {
            unregisterSensor()
            return
        }
        val timestampMillis = event.timestamp / 1_000_000L
        if (detector.onAccelerometerEvent(timestampMillis, event.values[0], event.values[1], event.values[2])) {
            if (!Settings.canDrawOverlays(this)) return
            val popupIntent = Intent(this, QuickAddActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(popupIntent)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun isPaused(): Boolean = System.currentTimeMillis() < pausedUntilMillis

    private fun shouldListen(forceUnlocked: Boolean = false): Boolean {
        val settings = InNOutRepository.get(this).settings
        val unlocked = forceUnlocked || !keyguardManager.isKeyguardLocked
        return settings.shakeEnabled.value &&
            !isPaused() &&
            screenOn &&
            powerManager.isInteractive &&
            unlocked
    }

    private fun updateSensorRegistration(forceUnlocked: Boolean = false) {
        if (shouldListen(forceUnlocked)) {
            registerSensor()
        } else {
            unregisterSensor()
        }
    }

    private fun scheduleRegistrationResync() {
        resyncJob?.cancel()
        resyncJob = serviceScope.launch {
            delay(250L)
            screenOn = powerManager.isInteractive
            updateSensorRegistration()
            delay(750L)
            screenOn = powerManager.isInteractive
            updateSensorRegistration()
        }
    }

    private fun registerSensor() {
        if (sensorRegistered) return
        val sensor = accelerometer ?: return
        detector.reset()
        sensorRegistered = sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    private fun unregisterSensor() {
        if (!sensorRegistered) return
        sensorManager.unregisterListener(this)
        sensorRegistered = false
        detector.reset()
    }

    private fun pauseForOneHour() {
        pauseJob?.cancel()
        pausedUntilMillis = System.currentTimeMillis() + ONE_HOUR_MILLIS
        updateSensorRegistration()
        notificationManager.notify(NOTIFICATION_ID, buildNotification(isPaused = true))
        pauseJob = serviceScope.launch {
            delay(ONE_HOUR_MILLIS)
            pausedUntilMillis = 0L
            notificationManager.notify(NOTIFICATION_ID, buildNotification(isPaused = false))
            updateSensorRegistration()
        }
    }

    private fun promoteToForeground(isPaused: Boolean) {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(isPaused), fgsType)
    }

    private fun buildNotification(isPaused: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val turnOffPendingIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ShakeService::class.java).setAction(ACTION_TURN_OFF),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_add)
            .setContentTitle(
                getString(
                    if (isPaused) R.string.shake_notification_paused else R.string.shake_notification_on
                )
            )
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)

        if (isPaused) {
            val resumePendingIntent = PendingIntent.getService(
                this,
                2,
                Intent(this, ShakeService::class.java).setAction(ACTION_RESUME),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, getString(R.string.shake_action_resume), resumePendingIntent)
        } else {
            val pausePendingIntent = PendingIntent.getService(
                this,
                3,
                Intent(this, ShakeService::class.java).setAction(ACTION_PAUSE_ONE_HOUR),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, getString(R.string.shake_action_pause), pausePendingIntent)
        }

        builder.addAction(0, getString(R.string.shake_action_turn_off), turnOffPendingIntent)
        return builder.build()
    }

    private fun stopShakeService() {
        unregisterSensor()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val CHANNEL_ID = "shake_trigger"
        const val NOTIFICATION_ID = 1001
        private const val ONE_HOUR_MILLIS = 3_600_000L

        const val ACTION_PAUSE_ONE_HOUR = "com.innout.app.shake.ACTION_PAUSE_ONE_HOUR"
        const val ACTION_RESUME = "com.innout.app.shake.ACTION_RESUME"
        const val ACTION_TURN_OFF = "com.innout.app.shake.ACTION_TURN_OFF"

        fun ensureChannel(context: Context, manager: NotificationManager) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.shake_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, ShakeService::class.java))
        }

        fun ensureRunningIfEnabled(context: Context) {
            val appContext = context.applicationContext
            if (SettingsStore.readShakeEnabled(appContext) && Settings.canDrawOverlays(appContext)) {
                runCatching { start(appContext) }
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ShakeService::class.java))
        }
    }
}
