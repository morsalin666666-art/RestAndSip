package com.restandsip.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.restandsip.app.domain.model.DailyLog
import com.restandsip.app.domain.model.StreakSummary
import com.restandsip.app.domain.repository.DailyLogRepository
import com.restandsip.app.domain.repository.SettingsRepository
import com.restandsip.app.domain.usecase.RecommendationCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HistoryUiState(
    val isCloudSignedIn: Boolean = false,
    val logs: List<DailyLog> = emptyList(),
    val streaks: StreakSummary = StreakSummary()
)

class HistoryViewModel(
    settingsRepository: SettingsRepository,
    dailyLogRepository: DailyLogRepository
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = combine(
        settingsRepository.settingsFlow,
        dailyLogRepository.observeRecentLogs(limitDays = 90)
    ) { settings, logs ->
        // When offline/logged out, show recent 14 days locally; when signed in, show up to 90 days.
        val visibleLogs = if (settings.userProfile.isCloudBacked) logs else logs.take(14)
        HistoryUiState(
            isCloudSignedIn = settings.userProfile.isCloudBacked,
            logs = visibleLogs,
            streaks = RecommendationCalculator.calculateStreaks(logs)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val dailyLogRepository: DailyLogRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(settingsRepository, dailyLogRepository) as T
        }
    }
}
