package com.restandsip.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.restandsip.app.RestAndSipApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles interactive notification action buttons directly without forcing the user to open the app:
 * - "I Drank Water": logs intake immediately in Room, clears notification, queues cloud sync
 * - "Took a Break": logs completed break, resets continuous screen-on timer, clears notification
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as RestAndSipApplication
        val container = app.container

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = container.settingsRepository.getSettings()
                when (intent.action) {
                    NotificationHelper.ACTION_LOG_WATER -> {
                        container.dailyLogRepository.logWaterIntake(
                            amountMl = settings.waterCupSizeMl,
                            currentTargetMl = settings.waterDailyTargetMl
                        )
                        NotificationHelper.cancelWaterReminder(context)
                        SyncWorker.enqueueOneTime(context)
                    }

                    NotificationHelper.ACTION_DISMISS_BREAK -> {
                        container.dailyLogRepository.recordScreenBreakCompleted(
                            currentTargetMl = settings.waterDailyTargetMl
                        )
                        NotificationHelper.cancelScreenBreakAlert(context)
                        if (settings.screenBreakEnabled) {
                            ScreenBreakMonitorService.resetTimer(context)
                        }
                        SyncWorker.enqueueOneTime(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
