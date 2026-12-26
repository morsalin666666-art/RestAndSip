package com.restandsip.app.domain.usecase

import com.restandsip.app.domain.model.DailyLog
import com.restandsip.app.domain.model.StreakSummary
import com.restandsip.app.domain.model.WaterPresets
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

data class PersonalizedRecommendation(
    val rawWaterEstimateMl: Int,
    val suggestedWaterTargetMl: Int,
    val suggestedBreakIntervalMinutes: Int,
    val isWaterClampedToMin: Boolean,
    val isWaterClampedToMax: Boolean
)

/**
 * Pure domain calculator for age & weight based health suggestions.
 * Keeps recommendations gentle and clamped within the app's simple preset options.
 */
object RecommendationCalculator {
    private const val ML_PER_KG = 35
    private const val MIN_TARGET_ML = 3000
    private const val MAX_TARGET_ML = 5000
    private const val STEP_ML = 500
    private const val GENTLE_BREAK_AGE_THRESHOLD = 50

    fun calculate(age: Int, weightKg: Int): PersonalizedRecommendation {
        val safeWeight = weightKg.coerceIn(25, 250)
        val safeAge = age.coerceIn(10, 120)

        val rawEstimate = safeWeight * ML_PER_KG
        val roundedToHalfLiter = ((rawEstimate.toDouble() / STEP_ML).roundToInt() * STEP_ML)
        val clamped = roundedToHalfLiter.coerceIn(MIN_TARGET_ML, MAX_TARGET_ML)

        val suggestedBreak = if (safeAge >= GENTLE_BREAK_AGE_THRESHOLD) {
            30
        } else {
            60
        }

        return PersonalizedRecommendation(
            rawWaterEstimateMl = rawEstimate,
            suggestedWaterTargetMl = WaterPresets.TARGET_ML_OPTIONS.minByOrNull { kotlin.math.abs(it - clamped) }
                ?: MIN_TARGET_ML,
            suggestedBreakIntervalMinutes = suggestedBreak,
            isWaterClampedToMin = rawEstimate < MIN_TARGET_ML,
            isWaterClampedToMax = rawEstimate > MAX_TARGET_ML
        )
    }

    /**
     * Computes consecutive daily streaks ending at [today] (or yesterday if today isn't completed yet).
     */
    fun calculateStreaks(logs: List<DailyLog>, today: LocalDate = LocalDate.now()): StreakSummary {
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE
        val byDate = logs.associateBy { it.dateKey }

        var waterStreak = 0
        var checkDate = if (byDate[today.format(formatter)]?.isWaterGoalMet == true) {
            today
        } else {
            today.minusDays(1)
        }
        while (byDate[checkDate.format(formatter)]?.isWaterGoalMet == true) {
            waterStreak++
            checkDate = checkDate.minusDays(1)
        }

        var breakStreak = 0
        var breakCheckDate = if ((byDate[today.format(formatter)]?.screenBreaksCompleted ?: 0) > 0) {
            today
        } else {
            today.minusDays(1)
        }
        while ((byDate[breakCheckDate.format(formatter)]?.screenBreaksCompleted ?: 0) > 0) {
            breakStreak++
            breakCheckDate = breakCheckDate.minusDays(1)
        }

        return StreakSummary(
            waterGoalStreakDays = waterStreak,
            screenBreakStreakDays = breakStreak,
            totalCupsLogged = logs.sumOf { it.waterCupsCount },
            totalBreaksTaken = logs.sumOf { it.screenBreaksCompleted }
        )
    }
}
