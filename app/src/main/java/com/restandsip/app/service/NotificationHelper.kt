package com.restandsip.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.restandsip.app.MainActivity
import com.restandsip.app.R

/**
 * Centralized notification channels and builders for:
 * 1) Silent foreground monitor status notification
 * 2) Friendly screen-break alert notification with "Took a Break" action
 * 3) Friendly water reminder notification with "I Drank Water" action
 */
object NotificationHelper {
    const val CHANNEL_MONITOR = "screen_break_monitor_channel"
    const val CHANNEL_SCREEN_BREAK = "screen_break_alert_channel"
    const val CHANNEL_WATER = "water_reminder_channel"

    const val NOTIFICATION_ID_MONITOR = 1001
    const val NOTIFICATION_ID_SCREEN_BREAK = 1002
    const val NOTIFICATION_ID_WATER = 1003

    const val ACTION_LOG_WATER = "com.restandsip.app.ACTION_LOG_WATER"
    const val ACTION_DISMISS_BREAK = "com.restandsip.app.ACTION_DISMISS_BREAK"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val monitorChannel = NotificationChannel(
            CHANNEL_MONITOR,
            context.getString(R.string.notif_channel_monitor_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_monitor_desc)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }

        val breakChannel = NotificationChannel(
            CHANNEL_SCREEN_BREAK,
            context.getString(R.string.notif_channel_break_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_break_desc)
            enableVibration(true)
        }

        val waterChannel = NotificationChannel(
            CHANNEL_WATER,
            context.getString(R.string.notif_channel_water_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_water_desc)
            enableVibration(true)
        }

        manager.createNotificationChannels(listOf(monitorChannel, breakChannel, waterChannel))
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildMonitorNotification(
        context: Context,
        elapsedMinutes: Int,
        targetMinutes: Int
    ): Notification {
        ensureChannels(context)
        return NotificationCompat.Builder(context, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_stat_eye_break)
            .setContentTitle(context.getString(R.string.notif_monitor_title))
            .setContentText(
                context.getString(
                    R.string.notif_monitor_body,
                    elapsedMinutes,
                    targetMinutes
                )
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent(context))
            .build()
    }

    fun showScreenBreakAlert(context: Context, targetMinutes: Int) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val dismissIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_DISMISS_BREAK
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            2001,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_SCREEN_BREAK)
            .setSmallIcon(R.drawable.ic_stat_eye_break)
            .setContentTitle(context.getString(R.string.notif_break_title))
            .setContentText(context.getString(R.string.notif_break_body, targetMinutes))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(context.getString(R.string.notif_break_body, targetMinutes))
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .addAction(
                R.drawable.ic_stat_eye_break,
                context.getString(R.string.action_took_break),
                dismissPendingIntent
            )
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_SCREEN_BREAK, notification)
        }
    }

    fun cancelScreenBreakAlert(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_SCREEN_BREAK)
    }

    fun showWaterReminder(context: Context, cupSizeMl: Int) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val drankIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_LOG_WATER
        }
        val drankPendingIntent = PendingIntent.getBroadcast(
            context,
            2002,
            drankIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WATER)
            .setSmallIcon(R.drawable.ic_stat_water_drop)
            .setContentTitle(context.getString(R.string.notif_water_title))
            .setContentText(context.getString(R.string.notif_water_body, cupSizeMl))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(context.getString(R.string.notif_water_body, cupSizeMl))
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .addAction(
                R.drawable.ic_stat_water_drop,
                context.getString(R.string.action_i_drank_water),
                drankPendingIntent
            )
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_WATER, notification)
        }
    }

    fun cancelWaterReminder(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_WATER)
    }

    fun canPostNotifications(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}
