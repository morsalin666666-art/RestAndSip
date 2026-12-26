package com.restandsip.app.domain.usecase

import com.restandsip.app.domain.model.DailyLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecommendationCalculatorTest {

    @Test
    fun calculatesGentler30MinBreakForOlderUsers() {
        val result = RecommendationCalculator.calculate(age = 62, weightKg = 70)
        assertEquals(30, result.suggestedBreakIntervalMinutes)
        assertEquals(2450, result.rawWaterEstimateMl)
        assertEquals(3000, result.suggestedWaterTargetMl)
        assertTrue(result.isWaterClampedToMin)
        assertFalse(result.isWaterClampedToMax)
    }

    @Test
    fun calculates60MinBreakAndRoundsWaterToNearestHalfLiter() {
        val result = RecommendationCalculator.calculate(age = 30, weightKg = 105)
        assertEquals(60, result.suggestedBreakIntervalMinutes)
        assertEquals(3675, result.rawWaterEstimateMl)
        assertEquals(3500, result.suggestedWaterTargetMl)
        assertFalse(result.isWaterClampedToMin)
        assertFalse(result.isWaterClampedToMax)
    }

    @Test
    fun clampsVeryHighWeightToMax5Liters() {
        val result = RecommendationCalculator.calculate(age = 45, weightKg = 170)
        assertEquals(5000, result.suggestedWaterTargetMl)
        assertTrue(result.isWaterClampedToMax)
        assertFalse(result.isWaterClampedToMin)
    }

    @Test
    fun ageThreshold50Uses30MinBreak() {
        val at50 = RecommendationCalculator.calculate(age = 50, weightKg = 90)
        val at49 = RecommendationCalculator.calculate(age = 49, weightKg = 90)
        assertEquals(30, at50.suggestedBreakIntervalMinutes)
        assertEquals(60, at49.suggestedBreakIntervalMinutes)
    }

    @Test
    fun computesWaterAndBreakStreaksAcrossConsecutiveDays() {
        val today = LocalDate.of(2026, 12, 26)
        val logs = listOf(
            DailyLog("2026-12-26", waterIntakeMl = 3000, waterTargetMl = 3000, waterCupsCount = 12, screenBreaksCompleted = 2),
            DailyLog("2026-12-25", waterIntakeMl = 3250, waterTargetMl = 3000, waterCupsCount = 13, screenBreaksCompleted = 1),
            DailyLog("2026-12-24", waterIntakeMl = 1500, waterTargetMl = 3000, waterCupsCount = 6, screenBreaksCompleted = 3),
            DailyLog("2026-12-23", waterIntakeMl = 3000, waterTargetMl = 3000, waterCupsCount = 12, screenBreaksCompleted = 0)
        )

        val summary = RecommendationCalculator.calculateStreaks(logs, today)
        assertEquals(2, summary.waterGoalStreakDays)
        assertEquals(3, summary.screenBreakStreakDays)
        assertEquals(43, summary.totalCupsLogged)
        assertEquals(6, summary.totalBreaksTaken)
    }

    @Test
    fun keepsYesterdayStreakAliveBeforeTodayIsCompleted() {
        val today = LocalDate.of(2026, 12, 26)
        val logs = listOf(
            DailyLog("2026-12-26", waterIntakeMl = 500, waterTargetMl = 3000, waterCupsCount = 2, screenBreaksCompleted = 0),
            DailyLog("2026-12-25", waterIntakeMl = 3000, waterTargetMl = 3000, waterCupsCount = 12, screenBreaksCompleted = 4),
            DailyLog("2026-12-24", waterIntakeMl = 3500, waterTargetMl = 3000, waterCupsCount = 14, screenBreaksCompleted = 2)
        )

        val summary = RecommendationCalculator.calculateStreaks(logs, today)
        assertEquals(2, summary.waterGoalStreakDays)
        assertEquals(2, summary.screenBreakStreakDays)
    }
}
