package com.restandsip.app.di

import android.content.Context
import com.restandsip.app.data.local.db.AppDatabase
import com.restandsip.app.data.local.prefs.UserPreferencesDataSource
import com.restandsip.app.data.remote.FirebaseAuthRepository
import com.restandsip.app.data.remote.FirestoreSyncRepository
import com.restandsip.app.data.repository.DailyLogRepositoryImpl
import com.restandsip.app.data.repository.SettingsRepositoryImpl
import com.restandsip.app.domain.repository.AuthRepository
import com.restandsip.app.domain.repository.DailyLogRepository
import com.restandsip.app.domain.repository.RemoteSyncRepository
import com.restandsip.app.domain.repository.SettingsRepository

/**
 * Simple manual dependency container keeping MVVM + Clean Architecture clear and fast to compile.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    private val preferencesDataSource: UserPreferencesDataSource by lazy {
        UserPreferencesDataSource(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepositoryImpl(preferencesDataSource)
    }

    val dailyLogRepository: DailyLogRepository by lazy {
        DailyLogRepositoryImpl(database.dailyLogDao())
    }

    val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository(appContext)
    }

    val remoteSyncRepository: RemoteSyncRepository by lazy {
        FirestoreSyncRepository(appContext)
    }
}
