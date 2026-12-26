package com.restandsip.app.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.restandsip.app.domain.model.AppSettings
import com.restandsip.app.domain.model.DailyLog
import com.restandsip.app.domain.model.ScreenBreakState
import com.restandsip.app.domain.repository.DailyLogRepository
import com.restandsip.app.domain.repository.SettingsRepository
import com.restandsip.app.service.NotificationHelper
import com.restandsip.app.service.ScreenBreakMonitorService
import com.restandsip.app.service.ScreenBreakStateHolder
import com.restandsip.app.service.SyncWorker
import com.restandsip.app.service.WaterReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val settings: AppSettings = AppSettings(),
    val todayLog: DailyLog = DailyLog(dateKey = ""),
    val screenBreakState: ScreenBreakState = ScreenBreakState(),
    val canUndoLastWater: Boolean = false
)

class HomeViewModel(
    private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val dailyLogRepository: DailyLogRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        settingsRepository.settingsFlow,
        dailyLogRepository.observeTodayLog(),
        ScreenBreakStateHolder.state,
        dailyLogRepository.observeTodayWaterEntries()
    ) { settings, todayLog, breakState, entries ->
        HomeUiState(
            settings = settings,
            todayLog = todayLog.copy(waterTargetMl = settings.waterDailyTargetMl),
            screenBreakState = breakState.copy(
                targetSeconds = settings.screenBreakIntervalMinutes * 60L,
                isMonitoring = settings.screenBreakEnabled && breakState.isMonitoring
            ),
            canUndoLastWater = entries.isNotEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun toggleScreenBreakReminder(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setScreenBreakEnabled(enabled)
            if (enabled) {
                runCatching { ScreenBreakMonitorService.start(appContext) }
            } else {
                runCatching { ScreenBreakMonitorService.stop(appContext) }
            }
        }
    }

    fun selectScreenBreakInterval(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setScreenBreakIntervalMinutes(minutes)
            if (uiState.value.settings.screenBreakEnabled) {
                ScreenBreakMonitorService.resetTimer(appContext)
            }
        }
    }

    fun dismissBreakAndResetTimer() {
        viewModelScope.launch {
            val targetMl = uiState.value.settings.waterDailyTargetMl
            dailyLogRepository.recordScreenBreakCompleted(targetMl)
            NotificationHelper.cancelScreenBreakAlert(appContext)
            if (uiState.value.settings.screenBreakEnabled) {
                ScreenBreakMonitorService.resetTimer(appContext)
            }
            SyncWorker.enqueueOneTime(appContext)
        }
    }

    fun toggleWaterReminder(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setWaterReminderEnabled(enabled)
            if (enabled) {
                WaterReminderScheduler.scheduleWaterReminder(
                    appContext,
                    uiState.value.settings.waterReminderIntervalMinutes
                )
            } else {
                WaterReminderScheduler.cancelWaterReminder(appContext)
            }
        }
    }

    fun selectWaterTarget(targetMl: Int) {
        viewModelScope.launch {
            settingsRepository.setWaterDailyTargetMl(targetMl)
            dailyLogRepository.updateTodayTarget(targetMl)
            SyncWorker.enqueueOneTime(appContext)
        }
    }

    fun selectWaterInterval(intervalMinutes: Int) {
        viewModelScope.launch {
            settingsRepository.setWaterReminderIntervalMinutes(intervalMinutes)
            if (uiState.value.settings.waterReminderEnabled) {
                WaterReminderScheduler.scheduleWaterReminder(appContext, intervalMinutes)
            }
        }
    }

    fun selectWaterCupSize(cupSizeMl: Int) {
        viewModelScope.launch {
            settingsRepository.setWaterCupSizeMl(cupSizeMl)
        }
    }

    fun confirmWaterIntake() {
        viewModelScope.launch {
            val current = uiState.value.settings
            dailyLogRepository.logWaterIntake(
                amountMl = current.waterCupSizeMl,
                currentTargetMl = current.waterDailyTargetMl
            )
            NotificationHelper.cancelWaterReminder(appContext)
            SyncWorker.enqueueOneTime(appContext)
        }
    }

    fun undoLastWaterIntake() {
        viewModelScope.launch {
            dailyLogRepository.undoLastWaterIntake(uiState.value.settings.waterDailyTargetMl)
            SyncWorker.enqueueOneTime(appContext)
        }
    }

    class Factory(
        private val appContext: Context,
        private val settingsRepository: SettingsRepository,
        private val dailyLogRepository: DailyLogRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(appContext, settingsRepository, dailyLogRepository) as T
        }
    }
}
