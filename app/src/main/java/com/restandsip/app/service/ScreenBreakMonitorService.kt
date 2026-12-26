package com.restandsip.app.service

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.restandsip.app.RestAndSipApplication
import com.restandsip.app.domain.model.ScreenBreakState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground Service that tracks uninterrupted screen-on duration (NOT total daily usage).
 *
 * Dynamically registers a BroadcastReceiver for:
 *  - Intent.ACTION_SCREEN_ON
 *  - Intent.ACTION_SCREEN_OFF
 *  - Intent.ACTION_USER_PRESENT
 *
 * Uses [SystemClock.elapsedRealtime] so wall-clock adjustments cannot break the timer.
 */
class ScreenBreakMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null
    private var settingsJob: Job? = null

    private var isReceiverRegistered = false
    private var isScreenCurrentlyOn = true
    private var sessionStartElapsedMs: Long = 0L
    private var targetMinutes: Int = 30
    private var breakAlertSentForCurrentSession = false
    private var lastNotificationMinute = -1

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    // Screen turned off -> reset uninterrupted session immediately
                    isScreenCurrentlyOn = false
                    breakAlertSentForCurrentSession = false
                    sessionStartElapsedMs = 0L
                    lastNotificationMinute = -1
                    NotificationHelper.cancelScreenBreakAlert(this@ScreenBreakMonitorService)
                    ScreenBreakStateHolder.reset(
                        isMonitoring = true,
                        targetMinutes = targetMinutes,
                        isScreenOn = false
                    )
                    updateForegroundNotification(elapsedMinutes = 0)
                }

                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    // Start a fresh session only when transitioning back from screen off.
                    // Prevents ACTION_USER_PRESENT right after ACTION_SCREEN_ON from resetting progress.
                    if (!isScreenCurrentlyOn || sessionStartElapsedMs == 0L) {
                        isScreenCurrentlyOn = true
                        sessionStartElapsedMs = SystemClock.elapsedRealtime()
                        breakAlertSentForCurrentSession = false
                        lastNotificationMinute = -1
                        publishCurrentState()
                        updateForegroundNotification(elapsedMinutes = 0)
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        isScreenCurrentlyOn = powerManager.isInteractive
        sessionStartElapsedMs = if (isScreenCurrentlyOn) SystemClock.elapsedRealtime() else 0L

        startAsForeground()
        registerScreenReceiver()
        observeSettings()
        startTicker()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopMonitoring()
                return START_NOT_STICKY
            }

            ACTION_RESET_TIMER -> {
                resetSessionTimer()
            }

            else -> {
                startAsForeground()
            }
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        val notification = NotificationHelper.buildMonitorNotification(
            context = this,
            elapsedMinutes = 0,
            targetMinutes = targetMinutes
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.NOTIFICATION_ID_MONITOR,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID_MONITOR, notification)
        }
    }

    private fun registerScreenReceiver() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        isReceiverRegistered = true
    }

    private fun observeSettings() {
        val container = (application as RestAndSipApplication).container
        settingsJob?.cancel()
        settingsJob = serviceScope.launch {
            container.settingsRepository.settingsFlow.collect { settings ->
                targetMinutes = settings.screenBreakIntervalMinutes.coerceAtLeast(1)
                if (!settings.screenBreakEnabled) {
                    stopMonitoring()
                    return@collect
                }
                publishCurrentState()
                val elapsedMin = (currentElapsedSeconds() / 60L).toInt()
                updateForegroundNotification(elapsedMin)
            }
        }
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive) {
                if (isScreenCurrentlyOn && sessionStartElapsedMs > 0L) {
                    val elapsedSec = currentElapsedSeconds()
                    val targetSec = targetMinutes * 60L

                    if (!breakAlertSentForCurrentSession && elapsedSec >= targetSec) {
                        breakAlertSentForCurrentSession = true
                        NotificationHelper.showScreenBreakAlert(
                            this@ScreenBreakMonitorService,
                            targetMinutes
                        )
                        recordBreakAlert()
                    }

                    publishCurrentState()

                    val elapsedMin = (elapsedSec / 60L).toInt()
                    if (elapsedMin != lastNotificationMinute) {
                        lastNotificationMinute = elapsedMin
                        updateForegroundNotification(elapsedMin)
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun resetSessionTimer() {
        breakAlertSentForCurrentSession = false
        lastNotificationMinute = -1
        NotificationHelper.cancelScreenBreakAlert(this)
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        isScreenCurrentlyOn = powerManager.isInteractive
        sessionStartElapsedMs = if (isScreenCurrentlyOn) SystemClock.elapsedRealtime() else 0L
        publishCurrentState()
        updateForegroundNotification(0)
    }

    private fun currentElapsedSeconds(): Long {
        if (!isScreenCurrentlyOn || sessionStartElapsedMs <= 0L) return 0L
        return ((SystemClock.elapsedRealtime() - sessionStartElapsedMs) / 1000L).coerceAtLeast(0L)
    }

    private fun publishCurrentState() {
        ScreenBreakStateHolder.update(
            ScreenBreakState(
                isMonitoring = true,
                isScreenOn = isScreenCurrentlyOn,
                elapsedSeconds = currentElapsedSeconds(),
                targetSeconds = targetMinutes * 60L,
                isBreakDue = breakAlertSentForCurrentSession
            )
        )
    }

    private fun updateForegroundNotification(elapsedMinutes: Int) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(
            NotificationHelper.NOTIFICATION_ID_MONITOR,
            NotificationHelper.buildMonitorNotification(this, elapsedMinutes, targetMinutes)
        )
    }

    private fun recordBreakAlert() {
        val container = (application as RestAndSipApplication).container
        serviceScope.launch {
            val settings = container.settingsRepository.getSettings()
            container.dailyLogRepository.recordScreenBreakAlert(settings.waterDailyTargetMl)
            SyncWorker.enqueueOneTime(this@ScreenBreakMonitorService)
        }
    }

    private fun stopMonitoring() {
        NotificationHelper.cancelScreenBreakAlert(this)
        ScreenBreakStateHolder.reset(isMonitoring = false, targetMinutes = targetMinutes)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (isReceiverRegistered) {
            runCatching { unregisterReceiver(screenStateReceiver) }
            isReceiverRegistered = false
        }
        timerJob?.cancel()
        settingsJob?.cancel()
        serviceScope.cancel()
        ScreenBreakStateHolder.reset(isMonitoring = false, targetMinutes = targetMinutes)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.restandsip.app.SCREEN_MONITOR_START"
        const val ACTION_STOP = "com.restandsip.app.SCREEN_MONITOR_STOP"
        const val ACTION_RESET_TIMER = "com.restandsip.app.SCREEN_MONITOR_RESET"

        fun start(context: Context) {
            val intent = Intent(context, ScreenBreakMonitorService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ScreenBreakMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun resetTimer(context: Context) {
            val intent = Intent(context, ScreenBreakMonitorService::class.java).apply {
                action = ACTION_RESET_TIMER
            }
            runCatching { context.startService(intent) }
        }
    }
}
