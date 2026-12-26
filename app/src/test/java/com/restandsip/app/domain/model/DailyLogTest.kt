package com.restandsip.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyLogTest {

    @Test
    fun progressAndRemainingClampCorrectly() {
        val half = DailyLog("2026-12-26", waterIntakeMl = 1500, waterTargetMl = 3000)
        assertEquals(0.5f, half.waterProgressFraction, 0.001f)
        assertEquals(1500, half.waterRemainingMl)
        assertFalse(half.isWaterGoalMet)

        val over = DailyLog("2026-12-26", waterIntakeMl = 3750, waterTargetMl = 3000)
        assertEquals(1.0f, over.waterProgressFraction, 0.001f)
        assertEquals(0, over.waterRemainingMl)
        assertTrue(over.isWaterGoalMet)
    }

    @Test
    fun screenBreakProgressClampsAtOne() {
        val state = ScreenBreakState(
            isMonitoring = true,
            isScreenOn = true,
            elapsedSeconds = 2000L,
            targetSeconds = 1800L,
            isBreakDue = true
        )
        assertEquals(1.0f, state.progressFraction, 0.001f)
        assertEquals(0L, state.remainingSeconds)
    }
}
