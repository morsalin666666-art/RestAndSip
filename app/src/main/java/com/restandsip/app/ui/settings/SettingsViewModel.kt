package com.restandsip.app.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.restandsip.app.domain.model.AppLanguage
import com.restandsip.app.domain.model.AppSettings
import com.restandsip.app.domain.model.ThemeMode
import com.restandsip.app.domain.model.UserProfile
import com.restandsip.app.domain.repository.AuthRepository
import com.restandsip.app.domain.repository.AuthResult
import com.restandsip.app.domain.repository.DailyLogRepository
import com.restandsip.app.domain.repository.RemoteSyncRepository
import com.restandsip.app.domain.repository.SettingsRepository
import com.restandsip.app.service.ScreenBreakMonitorService
import com.restandsip.app.service.SyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val isFirebaseConfigured: Boolean = false,
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val showProfileDialog: Boolean = false
)

class SettingsViewModel(
    private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val authRepository: AuthRepository,
    private val remoteSyncRepository: RemoteSyncRepository
) : ViewModel() {

    private val isSigningIn = MutableStateFlow(false)
    private val isSyncing = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val showProfileDialog = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsFlow,
        isSigningIn,
        isSyncing,
        statusMessage,
        showProfileDialog
    ) { settings, signingIn, syncing, message, dialogOpen ->
        SettingsUiState(
            settings = settings,
            isFirebaseConfigured = authRepository.isFirebaseConfigured,
            isSigningIn = signingIn,
            isSyncing = syncing,
            statusMessage = message,
            showProfileDialog = dialogOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(isFirebaseConfigured = authRepository.isFirebaseConfigured)
    )

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(themeMode)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
        }
    }

    fun openProfileDialog() {
        showProfileDialog.value = true
    }

    fun dismissProfileDialog() {
        showProfileDialog.value = false
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun signInWithGoogle(activityContext: Context) {
        if (isSigningIn.value) return
        viewModelScope.launch {
            isSigningIn.value = true
            statusMessage.value = null
            when (val result = authRepository.signInWithGoogle(activityContext)) {
                is AuthResult.Success -> {
                    val existing = settingsRepository.getSettings().userProfile
                    val merged = result.profile.copy(
                        age = existing.age,
                        weightKg = existing.weightKg,
                        profileCompleted = existing.age != null && existing.weightKg != null
                    )
                    settingsRepository.saveUserProfile(merged)
                    SyncWorker.enqueueOneTime(appContext)
                    // Ask for Age & Weight right after sign-in if not yet filled
                    if (!merged.profileCompleted) {
                        showProfileDialog.value = true
                    }
                }

                is AuthResult.Error -> {
                    statusMessage.value = result.message
                    if (result.isConfigMissing) {
                        // Still let the user enter Age/Weight offline right away
                        showProfileDialog.value = true
                    }
                }

                AuthResult.Cancelled -> Unit
            }
            isSigningIn.value = false
        }
    }

    fun saveProfile(
        age: Int,
        weightKg: Int,
        applySuggestions: Boolean,
        suggestedWaterMl: Int,
        suggestedBreakMin: Int
    ) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            val updatedProfile = current.userProfile.copy(
                age = age,
                weightKg = weightKg,
                profileCompleted = true
            )
            settingsRepository.saveUserProfile(updatedProfile)

            if (applySuggestions) {
                settingsRepository.setWaterDailyTargetMl(suggestedWaterMl)
                dailyLogRepository.updateTodayTarget(suggestedWaterMl)
                settingsRepository.setScreenBreakIntervalMinutes(suggestedBreakMin)
                if (current.screenBreakEnabled) {
                    ScreenBreakMonitorService.resetTimer(appContext)
                }
            }

            if (updatedProfile.isCloudBacked && !updatedProfile.uid.isNullOrBlank()) {
                SyncWorker.enqueueOneTime(appContext)
            }
            showProfileDialog.value = false
        }
    }

    fun syncNow() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            val settings = settingsRepository.getSettings()
            val uid = settings.userProfile.uid
            if (!remoteSyncRepository.isAvailable || !settings.userProfile.isCloudBacked || uid.isNullOrBlank()) {
                statusMessage.value = "OFFLINE_ONLY"
                isSyncing.value = false
                return@launch
            }

            val unsynced = dailyLogRepository.getUnsyncedLogs()
            val pushResult = remoteSyncRepository.pushDailyLogs(uid, unsynced)
            if (pushResult.isSuccess) {
                dailyLogRepository.markLogsSynced(unsynced.map { it.dateKey })
                remoteSyncRepository.syncUserProfile(uid, settings.userProfile)
                val pulled = remoteSyncRepository.pullDailyLogs(uid, limit = 90)
                pulled.getOrNull()?.let { dailyLogRepository.upsertRemoteLogs(it) }
                settingsRepository.setLastSyncedEpochMs(System.currentTimeMillis())
                statusMessage.value = "SYNC_SUCCESS"
            } else {
                statusMessage.value = "SYNC_FAILED"
            }
            isSyncing.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            settingsRepository.clearUserProfile()
        }
    }

    class Factory(
        private val appContext: Context,
        private val settingsRepository: SettingsRepository,
        private val dailyLogRepository: DailyLogRepository,
        private val authRepository: AuthRepository,
        private val remoteSyncRepository: RemoteSyncRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                appContext,
                settingsRepository,
                dailyLogRepository,
                authRepository,
                remoteSyncRepository
            ) as T
        }
    }
}
