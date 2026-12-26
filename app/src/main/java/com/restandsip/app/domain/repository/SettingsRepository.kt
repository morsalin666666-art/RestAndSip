package com.restandsip.app.domain.repository

import com.restandsip.app.domain.model.AppLanguage
import com.restandsip.app.domain.model.AppSettings
import com.restandsip.app.domain.model.ThemeMode
import com.restandsip.app.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settingsFlow: Flow<AppSettings>

    suspend fun getSettings(): AppSettings

    suspend fun setScreenBreakEnabled(enabled: Boolean)
    suspend fun setScreenBreakIntervalMinutes(minutes: Int)

    suspend fun setWaterReminderEnabled(enabled: Boolean)
    suspend fun setWaterDailyTargetMl(targetMl: Int)
    suspend fun setWaterReminderIntervalMinutes(minutes: Int)
    suspend fun setWaterCupSizeMl(cupSizeMl: Int)

    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setLanguage(language: AppLanguage)

    suspend fun saveUserProfile(profile: UserProfile)
    suspend fun clearUserProfile()
    suspend fun setLastSyncedEpochMs(epochMs: Long)
}
