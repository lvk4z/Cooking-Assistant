package com.example.cookingassistant.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CookingTimerStateTest {

    @Test
    fun restoreStepIndexUsesSavedValueAndKeepsItInRecipeBounds() {
        assertEquals(3, restoreCurrentStepIndex(savedIndex = 3, stepCount = 5))
        assertEquals(0, restoreCurrentStepIndex(savedIndex = -1, stepCount = 5))
        assertEquals(4, restoreCurrentStepIndex(savedIndex = 8, stepCount = 5))
    }

    @Test
    fun restoreKeepsDeadlineAndCalculatesRemainingTime() {
        val saved = saveCookingTimers(
            listOf(CookingTimer(stepIndex = 2, endTimeMillis = 12_500, remainingSeconds = 13))
        )

        val restored = restoreCookingTimers(saved, stepCount = 5, nowMillis = 4_001)

        assertEquals(
            listOf(CookingTimer(stepIndex = 2, endTimeMillis = 12_500, remainingSeconds = 9)),
            restored
        )
    }

    @Test
    fun restoreKeepsExpiredTimersAtZero() {
        val restored = restoreCookingTimers(
            savedTimers = listOf("1:1000"),
            stepCount = 3,
            nowMillis = 1_001
        )

        assertEquals(
            listOf(CookingTimer(stepIndex = 1, endTimeMillis = 1000, remainingSeconds = 0)),
            restored
        )
    }

    @Test
    fun restoreIgnoresInvalidAndDuplicateTimerEntries() {
        val restored = restoreCookingTimers(
            savedTimers = listOf("0:16000", "bad", "2:30000", "1:oops", "0:17000", "-1:9000"),
            stepCount = 2,
            nowMillis = 1_000
        )

        assertEquals(
            listOf(CookingTimer(stepIndex = 0, endTimeMillis = 16_000, remainingSeconds = 15)),
            restored
        )
    }
}
