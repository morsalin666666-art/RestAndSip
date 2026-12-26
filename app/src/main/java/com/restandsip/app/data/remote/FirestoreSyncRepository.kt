package com.restandsip.app.data.remote

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.restandsip.app.BuildConfig
import com.restandsip.app.domain.model.DailyLog
import com.restandsip.app.domain.model.UserProfile
import com.restandsip.app.domain.repository.RemoteSyncRepository
import kotlinx.coroutines.tasks.await

/**
 * Firestore remote sync repository.
 * Collection layout:
 *   users/{uid} (profile: age, weightKg, displayName, email, updatedAt)
 *   users/{uid}/daily_logs/{dateKey} (water & break summaries)
 *
 * Safely reports isAvailable = false until app/google-services.json is added.
 */
class FirestoreSyncRepository(
    private val appContext: Context
) : RemoteSyncRepository {

    override val isAvailable: Boolean
        get() = BuildConfig.FIREBASE_CONFIGURED && runCatching {
            FirebaseApp.getApps(appContext).isNotEmpty()
        }.getOrDefault(false)

    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()

    override suspend fun syncUserProfile(uid: String, profile: UserProfile): Boolean {
        if (!isAvailable) return false
        return runCatching {
            val data = hashMapOf<String, Any?>(
                "displayName" to profile.displayName,
                "email" to profile.email,
                "age" to profile.age,
                "weightKg" to profile.weightKg,
                "updatedAtEpochMs" to System.currentTimeMillis()
            )
            db().collection("users")
                .document(uid)
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    override suspend fun pushDailyLogs(uid: String, logs: List<DailyLog>): Result<Int> {
        if (!isAvailable) return Result.success(0)
        if (logs.isEmpty()) return Result.success(0)

        return runCatching {
            val firestore = db()
            val batch = firestore.batch()
            logs.forEach { log ->
                val ref = firestore.collection("users")
                    .document(uid)
                    .collection("daily_logs")
                    .document(log.dateKey)

                val data = hashMapOf(
                    "dateKey" to log.dateKey,
                    "waterIntakeMl" to log.waterIntakeMl,
                    "waterTargetMl" to log.waterTargetMl,
                    "waterCupsCount" to log.waterCupsCount,
                    "screenBreaksCompleted" to log.screenBreaksCompleted,
                    "screenBreakAlertsCount" to log.screenBreakAlertsCount,
                    "updatedAtEpochMs" to log.updatedAtEpochMs
                )
                batch.set(ref, data, SetOptions.merge())
            }
            batch.commit().await()
            logs.size
        }
    }

    override suspend fun pullDailyLogs(uid: String, limit: Int): Result<List<DailyLog>> {
        if (!isAvailable) return Result.success(emptyList())

        return runCatching {
            val snapshot = db().collection("users")
                .document(uid)
                .collection("daily_logs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()

            snapshot.documents.mapNotNull { doc ->
                val dateKey = doc.getString("dateKey") ?: doc.id
                DailyLog(
                    dateKey = dateKey,
                    waterIntakeMl = (doc.getLong("waterIntakeMl") ?: 0L).toInt(),
                    waterTargetMl = (doc.getLong("waterTargetMl") ?: 3000L).toInt(),
                    waterCupsCount = (doc.getLong("waterCupsCount") ?: 0L).toInt(),
                    screenBreaksCompleted = (doc.getLong("screenBreaksCompleted") ?: 0L).toInt(),
                    screenBreakAlertsCount = (doc.getLong("screenBreakAlertsCount") ?: 0L).toInt(),
                    updatedAtEpochMs = doc.getLong("updatedAtEpochMs") ?: 0L,
                    isSynced = true
                )
            }
        }
    }
}
