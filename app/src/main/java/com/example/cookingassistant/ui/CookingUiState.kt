package com.example.cookingassistant.ui

import com.example.cookingassistant.data.Recipe

data class CookingUiState(
    val recipe: Recipe? = null,
    val currentStepIndex: Int = 0,
    val timers: List<CookingTimer> = emptyList()
)

data class CookingTimer(
    val stepIndex: Int,
    val endTimeMillis: Long,
    val remainingSeconds: Int
)

internal fun restoreCurrentStepIndex(savedIndex: Int?, stepCount: Int): Int {
    require(stepCount > 0) { "Recipe must contain at least one step" }
    return (savedIndex ?: 0).coerceIn(0, stepCount - 1)
}

internal fun saveCookingTimers(timers: List<CookingTimer>): ArrayList<String> {
    return ArrayList(timers.map { "${it.stepIndex}:${it.endTimeMillis}" })
}

internal fun restoreCookingTimers(
    savedTimers: List<String>,
    stepCount: Int,
    nowMillis: Long
): List<CookingTimer> {
    val timers = savedTimers.mapNotNull { savedTimer ->
        val separator = savedTimer.indexOf(':')
        if (separator <= 0 || separator == savedTimer.lastIndex) return@mapNotNull null

        val stepIndex = savedTimer.substring(0, separator).toIntOrNull()
            ?: return@mapNotNull null
        val endTimeMillis = savedTimer.substring(separator + 1).toLongOrNull()
            ?: return@mapNotNull null
        if (stepIndex !in 0 until stepCount || endTimeMillis < 0) return@mapNotNull null

        CookingTimer(
            stepIndex = stepIndex,
            endTimeMillis = endTimeMillis,
            remainingSeconds = remainingSeconds(endTimeMillis, nowMillis)
        )
    }
    return timers.distinctBy { it.stepIndex }
}

internal fun remainingSeconds(endTimeMillis: Long, nowMillis: Long): Int {
    val remainingMillis = (endTimeMillis - nowMillis).coerceAtLeast(0)
    val seconds = remainingMillis / 1000 + if (remainingMillis % 1000 == 0L) 0 else 1
    return seconds.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}
