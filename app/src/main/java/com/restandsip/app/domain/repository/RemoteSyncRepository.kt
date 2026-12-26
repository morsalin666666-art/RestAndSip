package com.restandsip.app.domain.repository

import com.restandsip.app.domain.model.DailyLog
import com.restandsip.app.domain.model.UserProfile

sealed interface SyncResult {
    data class Success(val pushedCount: Int, val pulledCount: Int) : SyncResult
    data object SkippedNotConfigured : SyncResult
    data object SkippedSignedOut : SyncResult
    data class Failure(val errorMessage: String) : SyncResult
}

/**
 * Clean abstraction for cloud backup/restore (backed by Firebase Firestore when configured).
 */
interface RemoteSyncRepository {
    val isAvailable: Boolean
    suspend fun syncUserProfile(uid: String, profile: UserProfile): Boolean
    suspend fun pushDailyLogs(uid: String, logs: List<DailyLog>): Result<Int>
    suspend fun pullDailyLogs(uid: String, limit: Int = 90): Result<List<DailyLog>>
}
