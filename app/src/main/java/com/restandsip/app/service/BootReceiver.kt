package com.restandsip.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.restandsip.app.RestAndSipApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Resumes enabled reminders and screen-on monitoring automatically after device reboot or app update.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        val app = context.applicationContext as RestAndSipApplication
        val container = app.container

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = container.settingsRepository.getSettings()
                WaterReminderScheduler.scheduleMidnightReset(context)

                if (settings.waterReminderEnabled) {
                    WaterReminderScheduler.scheduleWaterReminder(
                        context,
                        settings.waterReminderIntervalMinutes
                    )
                }

                if (settings.screenBreakEnabled) {
                    runCatching { ScreenBreakMonitorService.start(context) }
                }

                SyncWorker.schedulePeriodic(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
