package com.restandsip.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.ZoneId

/**
 * Schedules periodic water reminders and the automatic midnight daily reset using AlarmManager.
 * Uses Doze-friendly non-exact alarms (`setAndAllowWhileIdle`) so no privileged
 * SCHEDULE_EXACT_ALARM permission dialog is ever required.
 */
object WaterReminderScheduler {
    const val ACTION_WATER_REMINDER = "com.restandsip.app.ALARM_WATER_REMINDER"
    const val ACTION_MIDNIGHT_RESET = "com.restandsip.app.ALARM_MIDNIGHT_RESET"

    private const val REQUEST_CODE_WATER = 3001
    private const val REQUEST_CODE_MIDNIGHT = 3002

    fun scheduleWaterReminder(context: Context, intervalMinutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAtMs = System.currentTimeMillis() + (intervalMinutes.coerceAtLeast(15) * 60_000L)
        val pendingIntent = waterPendingIntent(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent
            )
        } else {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent
            )
        }
    }

    fun cancelWaterReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(waterPendingIntent(context))
        NotificationHelper.cancelWaterReminder(context)
    }

    fun scheduleMidnightReset(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nextMidnightMs = LocalDate.now()
            .plusDays(1)
            .atStartOfDay(ZoneId.systemDefault())
            .plusSeconds(5)
            .toInstant()
            .toEpochMilli()

        val pendingIntent = midnightPendingIntent(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nextMidnightMs,
                pendingIntent
            )
        } else {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                nextMidnightMs,
                pendingIntent
            )
        }
    }

    private fun waterPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WaterReminderReceiver::class.java).apply {
            action = ACTION_WATER_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_WATER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun midnightPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WaterReminderReceiver::class.java).apply {
            action = ACTION_MIDNIGHT_RESET
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_MIDNIGHT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
