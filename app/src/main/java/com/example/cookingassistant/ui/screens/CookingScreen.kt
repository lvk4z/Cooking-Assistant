package com.example.cookingassistant.ui.screens

import android.content.res.Resources
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.cookingassistant.R
import com.example.cookingassistant.gesture.ProximityGestureAction
import com.example.cookingassistant.gesture.ProximityGestureManager
import com.example.cookingassistant.ui.CookingTimer
import com.example.cookingassistant.ui.CookingUiState
import com.example.cookingassistant.ui.CookingTimerScheduler
import com.example.cookingassistant.voice.TtsManager
import com.example.cookingassistant.voice.findQuestionIngredients
import com.example.cookingassistant.voice.isTimerRemainingQuestion
import java.text.NumberFormat

@Composable
fun CookingScreen(
    state: CookingUiState,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onRestartTimer: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recipe = state.recipe
    if (recipe == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.recipe_loading),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val step = recipe.steps[state.currentStepIndex]
    val context = LocalContext.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val currentOnNextStep by rememberUpdatedState(onNextStep)
    val currentOnPreviousStep by rememberUpdatedState(onPreviousStep)
    val currentStepText by rememberUpdatedState(step.text)
    var ttsManager by remember(context, recipe.id) {
        mutableStateOf<TtsManager?>(null)
    }
    var isSpeaking by remember(context, recipe.id) { mutableStateOf(false) }
    var screenStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var runningTimerSteps by remember(recipe.id) {
        mutableStateOf(state.timers.filter { it.remainingSeconds > 0 }.map { it.stepIndex }.toSet())
    }
    var notificationsAllowed by remember {
        mutableStateOf(CookingTimerScheduler.notificationPermissionGranted(context))
    }
    var exactAlarmsAllowed by remember {
        mutableStateOf(CookingTimerScheduler.hasExactAlarmAccess(context))
    }
    val gestureManager = remember(context, recipe.id) {
        ProximityGestureManager(context) { action ->
            when (action) {
                ProximityGestureAction.NEXT_STEP -> currentOnNextStep()
                ProximityGestureAction.PREVIOUS_STEP -> currentOnPreviousStep()
                ProximityGestureAction.READ_STEP -> ttsManager?.speak(currentStepText)
            }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = granted
    }
    val exactAlarmSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        exactAlarmsAllowed = CookingTimerScheduler.hasExactAlarmAccess(context)
    }

    DisposableEffect(context, recipe.id) {
        val manager = TtsManager(context) { isSpeaking = it }
        ttsManager = manager
        onDispose {
            manager.shutdown()
            ttsManager = null
        }
    }

    DisposableEffect(view) {
        val wasKeepingScreenOn = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = wasKeepingScreenOn }
    }

    DisposableEffect(lifecycleOwner, gestureManager) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            gestureManager.start()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    screenStarted = true
                    gestureManager.start()
                }
                Lifecycle.Event.ON_STOP -> {
                    screenStarted = false
                    gestureManager.stop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gestureManager.stop()
        }
    }

    LaunchedEffect(ttsManager, recipe.id, state.currentStepIndex, step.text) {
        ttsManager?.speak(step.text)
    }

    LaunchedEffect(state.timers, screenStarted, ttsManager) {
        val finishedTimers = state.timers.filter {
            it.remainingSeconds == 0 && it.stepIndex in runningTimerSteps
        }
        runningTimerSteps = state.timers
            .filter { it.remainingSeconds > 0 }
            .map { it.stepIndex }
            .toSet()

        if (screenStarted && finishedTimers.isNotEmpty()) {
            val message = finishedTimers
                .sortedBy { it.stepIndex }
                .joinToString(" ") { timer ->
                    val doneText = recipe.steps.getOrNull(timer.stepIndex)?.timerDoneText
                    if (doneText.isNullOrBlank()) {
                        resources.getString(R.string.timer_voice_finished, timer.stepIndex + 1)
                    } else {
                        resources.getString(
                            R.string.timer_voice_finished_with_action,
                            timer.stepIndex + 1,
                            doneText
                        )
                    }
                }
            ttsManager?.speak(message)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cooking_title, recipe.title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.cooking_step_progress,
                            state.currentStepIndex + 1,
                            recipe.steps.size
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = {
                            (state.currentStepIndex + 1).toFloat() / recipe.steps.size
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cooking_current_step),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = step.text,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (step.timerSeconds != null || state.timers.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.cooking_timers_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        step.timerSeconds?.let { seconds ->
                            val minutes = NumberFormat.getNumberInstance().apply {
                                maximumFractionDigits = 2
                            }.format(seconds / 60.0)
                            Text(
                                text = stringResource(R.string.cooking_step_time, minutes),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            FilledTonalButton(
                                onClick = onRestartTimer,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(text = stringResource(R.string.timer_restart))
                            }
                        }
                        state.timers.forEach { timer ->
                            Text(
                                text = if (timer.remainingSeconds == 0) {
                                    stringResource(R.string.timer_finished, timer.stepIndex + 1)
                                } else {
                                    stringResource(
                                        R.string.timer_remaining,
                                        timer.stepIndex + 1,
                                        timer.remainingSeconds / 60,
                                        timer.remainingSeconds % 60
                                    )
                                },
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            if (!notificationsAllowed) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = stringResource(R.string.timer_notification_permission_denied))
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(
                                        android.Manifest.permission.POST_NOTIFICATIONS
                                    )
                                }
                            }
                        ) {
                            Text(text = stringResource(R.string.timer_notification_permission_button))
                        }
                    }
                }
            }
            if (!exactAlarmsAllowed) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = stringResource(R.string.timer_exact_alarm_denied))
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    exactAlarmSettingsLauncher.launch(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            }
                        ) {
                            Text(text = stringResource(R.string.timer_exact_alarm_button))
                        }
                    }
                }
            }

            SpeechTranscription(
                onNextStep = onNextStep,
                onPreviousStep = onPreviousStep,
                onRepeatStep = { ttsManager?.speak(step.text) },
                onQuestion = { question ->
                    if (isTimerRemainingQuestion(question)) {
                        ttsManager?.speak(timerRemainingAnswer(state.timers, resources))
                    } else {
                        val matches = findQuestionIngredients(
                            question,
                            recipe.ingredients
                        )
                        if (matches != null) {
                            val answer = when (matches.size) {
                                0 -> resources.getString(R.string.speech_ingredient_unknown)
                                1 -> resources.getString(
                                    R.string.speech_ingredient_answer,
                                    matches[0].amount
                                )
                                else -> resources.getString(
                                    R.string.speech_ingredient_multiple
                                )
                            }
                            ttsManager?.speak(answer)
                        }
                    }
                },
                isSpeaking = isSpeaking
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onPreviousStep,
                enabled = state.currentStepIndex > 0,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = stringResource(R.string.cooking_previous_step))
            }
            Button(
                onClick = onNextStep,
                enabled = state.currentStepIndex < recipe.steps.lastIndex,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = stringResource(R.string.cooking_next_step))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = { ttsManager?.speak(step.text) },
                enabled = ttsManager != null,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = stringResource(R.string.cooking_repeat_step))
            }
            OutlinedButton(
                onClick = {
                    ttsManager?.stop()
                    onExit()
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = stringResource(R.string.cooking_exit))
            }
        }
    }
}

private fun timerRemainingAnswer(timers: List<CookingTimer>, resources: Resources): String {
    val activeTimers = timers
        .filter { it.remainingSeconds > 0 }
        .sortedBy { it.stepIndex }
    if (activeTimers.isEmpty()) return resources.getString(R.string.timer_voice_none_active)

    return activeTimers.joinToString(" ") { timer ->
        val duration = formatTimerDuration(timer.remainingSeconds, resources)
        resources.getString(R.string.timer_voice_remaining, timer.stepIndex + 1, duration)
    }
}

private fun formatTimerDuration(seconds: Int, resources: Resources): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    val minuteText = if (minutes > 0) {
        resources.getQuantityString(R.plurals.timer_minutes, minutes, minutes)
    } else {
        null
    }
    val secondText = if (remainingSeconds > 0 || minuteText == null) {
        resources.getQuantityString(
            R.plurals.timer_seconds,
            remainingSeconds,
            remainingSeconds
        )
    } else {
        null
    }

    return listOfNotNull(minuteText, secondText).joinToString(" i ")
}
