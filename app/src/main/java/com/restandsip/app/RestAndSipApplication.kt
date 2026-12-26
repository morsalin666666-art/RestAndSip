package com.restandsip.app

import android.app.Application
import com.restandsip.app.di.AppContainer
import com.restandsip.app.service.NotificationHelper
import com.restandsip.app.service.SyncWorker
import com.restandsip.app.service.WaterReminderScheduler

class RestAndSipApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        WaterReminderScheduler.scheduleMidnightReset(this)
        SyncWorker.schedulePeriodic(this)
    }
}
