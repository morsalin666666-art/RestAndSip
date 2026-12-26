package com.restandsip.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.restandsip.app.RestAndSipApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Fires periodic water reminder notifications and performs the automatic midnight rollover.
 */
class WaterReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as RestAndSipApplication
        val container = app.container

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = container.settingsRepository.getSettings()
                when (intent.action) {
                    WaterReminderScheduler.ACTION_WATER_REMINDER -> {
                        if (settings.waterReminderEnabled) {
                            NotificationHelper.showWaterReminder(context, settings.waterCupSizeMl)
                            WaterReminderScheduler.scheduleWaterReminder(
                                context,
                                settings.waterReminderIntervalMinutes
                            )
                        }
                    }

                    WaterReminderScheduler.ACTION_MIDNIGHT_RESET -> {
                        // Ensure a fresh 0ml record exists for the new day and clear stale alerts
                        container.dailyLogRepository.ensureTodayLogExists(settings.waterDailyTargetMl)
                        NotificationHelper.cancelWaterReminder(context)
                        WaterReminderScheduler.scheduleMidnightReset(context)
                        SyncWorker.enqueueOneTime(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
