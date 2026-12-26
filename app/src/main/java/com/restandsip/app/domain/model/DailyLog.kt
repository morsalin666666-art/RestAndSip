package com.restandsip.app.domain.model

import kotlin.math.min

/**
 * Aggregated daily progress record for one calendar day (yyyy-MM-dd in local timezone).
 */
data class DailyLog(
    val dateKey: String,
    val waterIntakeMl: Int = 0,
    val waterTargetMl: Int = WaterPresets.DEFAULT_TARGET_ML,
    val waterCupsCount: Int = 0,
    val screenBreaksCompleted: Int = 0,
    val screenBreakAlertsCount: Int = 0,
    val updatedAtEpochMs: Long = 0L,
    val isSynced: Boolean = false
) {
    val waterProgressFraction: Float
        get() = if (waterTargetMl <= 0) 0f else min(1f, waterIntakeMl.toFloat() / waterTargetMl.toFloat())

    val isWaterGoalMet: Boolean
        get() = waterTargetMl > 0 && waterIntakeMl >= waterTargetMl

    val waterRemainingMl: Int
        get() = (waterTargetMl - waterIntakeMl).coerceAtLeast(0)
}

data class WaterIntakeEntry(
    val id: Long = 0L,
    val dateKey: String,
    val amountMl: Int,
    val timestampEpochMs: Long
)

data class ScreenBreakState(
    val isMonitoring: Boolean = false,
    val isScreenOn: Boolean = true,
    val elapsedSeconds: Long = 0L,
    val targetSeconds: Long = ScreenBreakPresets.DEFAULT_INTERVAL_MINUTES * 60L,
    val isBreakDue: Boolean = false
) {
    val progressFraction: Float
        get() = if (targetSeconds <= 0L) 0f else min(1f, elapsedSeconds.toFloat() / targetSeconds.toFloat())

    val remainingSeconds: Long
        get() = (targetSeconds - elapsedSeconds).coerceAtLeast(0L)
}

data class StreakSummary(
    val waterGoalStreakDays: Int = 0,
    val screenBreakStreakDays: Int = 0,
    val totalCupsLogged: Int = 0,
    val totalBreaksTaken: Int = 0
)
