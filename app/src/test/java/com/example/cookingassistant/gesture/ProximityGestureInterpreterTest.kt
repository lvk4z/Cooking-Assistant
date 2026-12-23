package com.example.cookingassistant.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProximityGestureInterpreterTest {

    @Test
    fun singleWaveTriggersNextStepAfterDoubleWaveWindow() {
        val interpreter = ProximityGestureInterpreter()

        val nearEvent = interpreter.onProximityChanged(isNear = true, nowMs = 1_000)
        assertNull(nearEvent.action)
        assertTrue(nearEvent.scheduleHoldCheck)

        val farEvent = interpreter.onProximityChanged(isNear = false, nowMs = 1_150)
        assertNull(farEvent.action)
        assertTrue(farEvent.scheduleSingleWaveCheck)
        assertTrue(farEvent.cancelHoldCheck)

        assertEquals(
            ProximityGestureAction.NEXT_STEP,
            interpreter.onSingleWaveTimeout(nowMs = 1_750)
        )
    }

    @Test
    fun doubleWaveTriggersPreviousStepImmediately() {
        val interpreter = ProximityGestureInterpreter()

        interpreter.onProximityChanged(isNear = true, nowMs = 1_000)
        interpreter.onProximityChanged(isNear = false, nowMs = 1_120)

        val secondNear = interpreter.onProximityChanged(isNear = true, nowMs = 1_300)
        assertTrue(secondNear.cancelSingleWaveCheck)

        val secondFar = interpreter.onProximityChanged(isNear = false, nowMs = 1_420)
        assertEquals(ProximityGestureAction.PREVIOUS_STEP, secondFar.action)
        assertNull(interpreter.onSingleWaveTimeout(nowMs = 2_020))
    }

    @Test
    fun holdingNearTriggersReadStepAndDoesNotTriggerWaveOnRelease() {
        val interpreter = ProximityGestureInterpreter()

        interpreter.onProximityChanged(isNear = true, nowMs = 1_000)
        assertNull(interpreter.onHoldTimeout(nowMs = 1_500))
        assertEquals(
            ProximityGestureAction.READ_STEP,
            interpreter.onHoldTimeout(nowMs = 1_800)
        )

        val release = interpreter.onProximityChanged(isNear = false, nowMs = 2_300)
        assertNull(release.action)
        assertFalse(release.scheduleSingleWaveCheck)
        assertNull(interpreter.onSingleWaveTimeout(nowMs = 2_900))
    }

    @Test
    fun ignoresVeryShortNoiseAndRespectsCooldown() {
        val interpreter = ProximityGestureInterpreter()

        interpreter.onProximityChanged(isNear = true, nowMs = 1_000)
        val noiseRelease = interpreter.onProximityChanged(isNear = false, nowMs = 1_010)
        assertNull(noiseRelease.action)
        assertFalse(noiseRelease.scheduleSingleWaveCheck)

        interpreter.onProximityChanged(isNear = true, nowMs = 2_000)
        interpreter.onProximityChanged(isNear = false, nowMs = 2_120)
        assertEquals(
            ProximityGestureAction.NEXT_STEP,
            interpreter.onSingleWaveTimeout(nowMs = 2_720)
        )

        val duringCooldown = interpreter.onProximityChanged(isNear = true, nowMs = 2_900)
        assertFalse(duringCooldown.scheduleHoldCheck)
    }
}
