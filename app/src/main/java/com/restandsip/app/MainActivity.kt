package com.restandsip.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.restandsip.app.service.ScreenBreakMonitorService
import com.restandsip.app.service.WaterReminderScheduler
import com.restandsip.app.ui.navigation.RestAndSipApp
import kotlinx.coroutines.launch

/**
 * Extends [AppCompatActivity] so instant bilingual switching via
 * `AppCompatDelegate.setApplicationLocales` works smoothly on Android 7 through 15+.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as RestAndSipApplication).container

        // Ensure active reminders & today's log stay properly initialized whenever the app opens
        lifecycleScope.launch {
            val settings = container.settingsRepository.getSettings()
            container.dailyLogRepository.ensureTodayLogExists(settings.waterDailyTargetMl)
            WaterReminderScheduler.scheduleMidnightReset(this@MainActivity)
            if (settings.screenBreakEnabled) {
                runCatching { ScreenBreakMonitorService.start(this@MainActivity) }
            }
        }

        setContent {
            RestAndSipApp(container = container)
        }
    }
}
