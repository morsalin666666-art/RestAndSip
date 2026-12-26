package com.restandsip.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.restandsip.app.domain.model.DailyLog

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey
    val dateKey: String, // ISO-8601 local date yyyy-MM-dd
    val waterIntakeMl: Int = 0,
    val waterTargetMl: Int = 3000,
    val waterCupsCount: Int = 0,
    val screenBreaksCompleted: Int = 0,
    val screenBreakAlertsCount: Int = 0,
    val updatedAtEpochMs: Long = 0L,
    val isSynced: Boolean = false
)

fun DailyLogEntity.toDomain(): DailyLog = DailyLog(
    dateKey = dateKey,
    waterIntakeMl = waterIntakeMl,
    waterTargetMl = waterTargetMl,
    waterCupsCount = waterCupsCount,
    screenBreaksCompleted = screenBreaksCompleted,
    screenBreakAlertsCount = screenBreakAlertsCount,
    updatedAtEpochMs = updatedAtEpochMs,
    isSynced = isSynced
)

fun DailyLog.toEntity(): DailyLogEntity = DailyLogEntity(
    dateKey = dateKey,
    waterIntakeMl = waterIntakeMl,
    waterTargetMl = waterTargetMl,
    waterCupsCount = waterCupsCount,
    screenBreaksCompleted = screenBreaksCompleted,
    screenBreakAlertsCount = screenBreakAlertsCount,
    updatedAtEpochMs = updatedAtEpochMs,
    isSynced = isSynced
)
