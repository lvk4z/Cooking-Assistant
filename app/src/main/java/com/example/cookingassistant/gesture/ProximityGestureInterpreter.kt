package com.example.cookingassistant.gesture

enum class ProximityGestureAction {
    NEXT_STEP,
    PREVIOUS_STEP,
    READ_STEP
}

data class ProximityGestureEvent(
    val action: ProximityGestureAction? = null,
    val scheduleHoldCheck: Boolean = false,
    val scheduleSingleWaveCheck: Boolean = false,
    val cancelHoldCheck: Boolean = false,
    val cancelSingleWaveCheck: Boolean = false
)

class ProximityGestureInterpreter(
    private val minWaveMs: Long = MIN_WAVE_MS,
    private val holdThresholdMs: Long = HOLD_THRESHOLD_MS,
    private val cooldownMs: Long = COOLDOWN_MS
) {
    private var currentlyNear = false
    private var nearStartMs = 0L
    private var holdTriggered = false
    private var waveCount = 0
    private var lastActionMs = Long.MIN_VALUE / 2

    fun onProximityChanged(isNear: Boolean, nowMs: Long): ProximityGestureEvent {
        if (isNear == currentlyNear) return ProximityGestureEvent()

        if (nowMs - lastActionMs < cooldownMs) {
            currentlyNear = isNear
            holdTriggered = false
            waveCount = 0
            return ProximityGestureEvent(cancelHoldCheck = true, cancelSingleWaveCheck = true)
        }

        if (isNear) {
            currentlyNear = true
            nearStartMs = nowMs
            holdTriggered = false
            return ProximityGestureEvent(
                scheduleHoldCheck = true,
                cancelSingleWaveCheck = true
            )
        }

        currentlyNear = false
        if (holdTriggered) {
            holdTriggered = false
            return ProximityGestureEvent(cancelHoldCheck = true, cancelSingleWaveCheck = true)
        }

        val duration = nowMs - nearStartMs
        if (duration in minWaveMs until holdThresholdMs) {
            waveCount++
            if (waveCount >= 2) {
                waveCount = 0
                lastActionMs = nowMs
                return ProximityGestureEvent(
                    action = ProximityGestureAction.PREVIOUS_STEP,
                    cancelHoldCheck = true,
                    cancelSingleWaveCheck = true
                )
            }
            return ProximityGestureEvent(
                scheduleSingleWaveCheck = true,
                cancelHoldCheck = true
            )
        }

        waveCount = 0
        return ProximityGestureEvent(cancelHoldCheck = true, cancelSingleWaveCheck = true)
    }

    fun onHoldTimeout(nowMs: Long): ProximityGestureAction? {
        if (currentlyNear && !holdTriggered && nowMs - nearStartMs >= holdThresholdMs) {
            holdTriggered = true
            waveCount = 0
            lastActionMs = nowMs
            return ProximityGestureAction.READ_STEP
        }
        return null
    }

    fun onSingleWaveTimeout(nowMs: Long): ProximityGestureAction? {
        if (!currentlyNear && waveCount == 1) {
            waveCount = 0
            lastActionMs = nowMs
            return ProximityGestureAction.NEXT_STEP
        }
        return null
    }

    fun reset() {
        currentlyNear = false
        nearStartMs = 0L
        holdTriggered = false
        waveCount = 0
    }

    companion object {
        const val MIN_WAVE_MS = 30L
        const val HOLD_THRESHOLD_MS = 800L
        const val DOUBLE_WAVE_WINDOW_MS = 600L
        const val COOLDOWN_MS = 400L
    }
}
