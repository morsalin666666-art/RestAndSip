package com.restandsip.app.service

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.restandsip.app.RestAndSipApplication
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager job that automatically pushes unsynced local Room records
 * to Firebase Firestore whenever the device has network connectivity and the user is signed in.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as RestAndSipApplication).container
        val remoteSync = container.remoteSyncRepository
        if (!remoteSync.isAvailable) {
            return Result.success()
        }

        val settings = container.settingsRepository.getSettings()
        val uid = settings.userProfile.uid
        if (!settings.userProfile.isSignedIn || !settings.userProfile.isCloudBacked || uid.isNullOrBlank()) {
            return Result.success()
        }

        return try {
            // 1) Push unsynced local records first (offline-first source of truth)
            val unsynced = container.dailyLogRepository.getUnsyncedLogs()
            if (unsynced.isNotEmpty()) {
                val pushResult = remoteSync.pushDailyLogs(uid, unsynced)
                if (pushResult.isSuccess) {
                    container.dailyLogRepository.markLogsSynced(unsynced.map { it.dateKey })
                } else {
                    return Result.retry()
                }
            }

            // 2) Keep user profile metadata synced
            remoteSync.syncUserProfile(uid, settings.userProfile)

            // 3) Pull recent remote history to merge logs from other devices
            val pullResult = remoteSync.pullDailyLogs(uid, limit = 90)
            pullResult.getOrNull()?.let { remoteLogs ->
                container.dailyLogRepository.upsertRemoteLogs(remoteLogs)
            }

            container.settingsRepository.setLastSyncedEpochMs(System.currentTimeMillis())
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_ONE_TIME = "rest_and_sip_one_time_sync"
        private const val UNIQUE_PERIODIC = "rest_and_sip_periodic_sync"

        private val networkConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun enqueueOneTime(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(networkConstraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_ONE_TIME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(networkConstraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
