package com.restandsip.app.domain.repository

import com.restandsip.app.domain.model.DailyLog
import com.restandsip.app.domain.model.WaterIntakeEntry
import kotlinx.coroutines.flow.Flow

interface DailyLogRepository {
    fun observeTodayLog(): Flow<DailyLog>
    fun observeRecentLogs(limitDays: Int = 30): Flow<List<DailyLog>>
    fun observeTodayWaterEntries(): Flow<List<WaterIntakeEntry>>

    suspend fun getTodayLog(): DailyLog
    suspend fun logWaterIntake(amountMl: Int, currentTargetMl: Int): DailyLog
    suspend fun undoLastWaterIntake(currentTargetMl: Int): DailyLog?
    suspend fun recordScreenBreakAlert(currentTargetMl: Int)
    suspend fun recordScreenBreakCompleted(currentTargetMl: Int)
    suspend fun ensureTodayLogExists(currentTargetMl: Int)
    suspend fun updateTodayTarget(targetMl: Int)

    suspend fun getUnsyncedLogs(): List<DailyLog>
    suspend fun markLogsSynced(dateKeys: List<String>)
    suspend fun upsertRemoteLogs(remoteLogs: List<DailyLog>)
}
