package com.restandsip.app.data.repository

import com.restandsip.app.data.local.prefs.UserPreferencesDataSource
import com.restandsip.app.domain.model.AppLanguage
import com.restandsip.app.domain.model.AppSettings
import com.restandsip.app.domain.model.ThemeMode
import com.restandsip.app.domain.model.UserProfile
import com.restandsip.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class SettingsRepositoryImpl(
    private val preferencesDataSource: UserPreferencesDataSource
) : SettingsRepository {

    override val settingsFlow: Flow<AppSettings> = preferencesDataSource.settingsFlow

    override suspend fun getSettings(): AppSettings = settingsFlow.first()

    override suspend fun setScreenBreakEnabled(enabled: Boolean) =
        preferencesDataSource.setScreenBreakEnabled(enabled)

    override suspend fun setScreenBreakIntervalMinutes(minutes: Int) =
        preferencesDataSource.setScreenBreakIntervalMinutes(minutes)

    override suspend fun setWaterReminderEnabled(enabled: Boolean) =
        preferencesDataSource.setWaterReminderEnabled(enabled)

    override suspend fun setWaterDailyTargetMl(targetMl: Int) =
        preferencesDataSource.setWaterDailyTargetMl(targetMl)

    override suspend fun setWaterReminderIntervalMinutes(minutes: Int) =
        preferencesDataSource.setWaterReminderIntervalMinutes(minutes)

    override suspend fun setWaterCupSizeMl(cupSizeMl: Int) =
        preferencesDataSource.setWaterCupSizeMl(cupSizeMl)

    override suspend fun setThemeMode(themeMode: ThemeMode) =
        preferencesDataSource.setThemeMode(themeMode)

    override suspend fun setLanguage(language: AppLanguage) =
        preferencesDataSource.setLanguage(language)

    override suspend fun saveUserProfile(profile: UserProfile) =
        preferencesDataSource.saveUserProfile(profile)

    override suspend fun clearUserProfile() =
        preferencesDataSource.clearUserProfile()

    override suspend fun setLastSyncedEpochMs(epochMs: Long) =
        preferencesDataSource.setLastSyncedEpochMs(epochMs)
}
