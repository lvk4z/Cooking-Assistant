package com.example.cookingassistant.ui

import android.os.SystemClock
import android.util.Log
import android.content.Context
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cookingassistant.data.RecipeRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class CookingViewModel(
    private val repository: RecipeRepository,
    private val recipeId: Int,
    context: Context,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val timerScheduler = CookingTimerScheduler(context)
    private val _uiState = MutableStateFlow(CookingUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loadedRecipe = requireNotNull(repository.getById(recipeId)) {
                "Recipe not found: $recipeId"
            }
            require(loadedRecipe.steps.isNotEmpty()) { "Recipe has no steps: $recipeId" }

            val restoredStepIndex = restoreCurrentStepIndex(
                savedStateHandle.get(KEY_CURRENT_STEP_INDEX),
                loadedRecipe.steps.size
            )
            val restoredTimers = restoreCookingTimers(
                savedStateHandle.get<ArrayList<String>>(KEY_TIMERS) ?: arrayListOf(),
                loadedRecipe.steps.size,
                SystemClock.elapsedRealtime()
            )
            _uiState.value = CookingUiState(
                recipe = loadedRecipe,
                currentStepIndex = restoredStepIndex,
                timers = restoredTimers
            )

            restoredTimers.filter { it.remainingSeconds > 0 }.forEach { timer ->
                timerScheduler.schedule(
                    loadedRecipe.id,
                    loadedRecipe.title,
                    timer.stepIndex,
                    timer.endTimeMillis,
                    loadedRecipe.steps[timer.stepIndex].timerDoneText
                )
            }
            saveProgress()
            startTimerIfNeeded(restoredStepIndex)

            while (true) {
                delay(1000.milliseconds)
                val now = SystemClock.elapsedRealtime()
                _uiState.update { state ->
                    state.copy(timers = state.timers.map { timer ->
                        timer.copy(remainingSeconds = remainingSeconds(timer.endTimeMillis, now))
                    })
                }
            }
        }
    }

    fun nextStep() {
        val recipe = _uiState.value.recipe ?: return
        _uiState.update { state ->
            if (state.currentStepIndex < recipe.steps.lastIndex) {
                state.copy(currentStepIndex = state.currentStepIndex + 1)
            } else {
                state
            }
        }
        saveProgress()
        startTimerIfNeeded(_uiState.value.currentStepIndex)
    }

    fun previousStep() {
        if (_uiState.value.recipe == null) return
        _uiState.update { state ->
            if (state.currentStepIndex > 0) {
                state.copy(currentStepIndex = state.currentStepIndex - 1)
            } else {
                state
            }
        }
        saveProgress()
        startTimerIfNeeded(_uiState.value.currentStepIndex)
    }

    private fun startTimerIfNeeded(stepIndex: Int) {
        val recipe = _uiState.value.recipe ?: return
        val seconds = recipe.steps[stepIndex].timerSeconds ?: return
        if (seconds <= 0 || _uiState.value.timers.any { it.stepIndex == stepIndex }) return
        startTimer(stepIndex, seconds)
    }

    fun restartCurrentTimer() {
        val recipe = _uiState.value.recipe ?: return
        val stepIndex = _uiState.value.currentStepIndex
        val seconds = recipe.steps[stepIndex].timerSeconds ?: return
        if (seconds <= 0) return
        startTimer(stepIndex, seconds)
    }

    private fun startTimer(stepIndex: Int, seconds: Int) {
        val recipe = _uiState.value.recipe ?: return
        val timer = CookingTimer(
            stepIndex = stepIndex,
            endTimeMillis = SystemClock.elapsedRealtime() + seconds * 1000L,
            remainingSeconds = seconds
        )
        _uiState.update { state ->
            state.copy(timers = state.timers.filterNot { it.stepIndex == stepIndex } + timer)
        }
        saveProgress()
        timerScheduler.schedule(
            recipe.id,
            recipe.title,
            stepIndex,
            timer.endTimeMillis,
            recipe.steps[stepIndex].timerDoneText
        )
        Log.d("CookingTimer", "Timer started for step ${stepIndex + 1}")
    }

    private fun saveProgress() {
        val state = _uiState.value
        savedStateHandle[KEY_CURRENT_STEP_INDEX] = state.currentStepIndex
        savedStateHandle[KEY_TIMERS] = saveCookingTimers(state.timers)
    }

    override fun onCleared() {
        val recipe = _uiState.value.recipe
        if (recipe != null) {
            _uiState.value.timers.forEach { timer ->
                timerScheduler.cancel(recipe.id, recipe.title, timer.stepIndex)
            }
        }
        super.onCleared()
    }

    companion object {
        private const val KEY_CURRENT_STEP_INDEX = "current_step_index"
        private const val KEY_TIMERS = "cooking_timers"

        fun factory(repository: RecipeRepository, recipeId: Int, context: Context) = viewModelFactory {
            initializer {
                CookingViewModel(
                    repository,
                    recipeId,
                    context.applicationContext,
                    createSavedStateHandle()
                )
            }
        }
    }
}
