package com.example.cookingassistant.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.cookingassistant.R
import com.example.cookingassistant.voice.SpeechManager
import com.example.cookingassistant.voice.handleVoiceCommand

@Composable
fun SpeechTranscription(
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onRepeatStep: () -> Unit,
    onQuestion: (String) -> Unit,
    isSpeaking: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnNextStep by rememberUpdatedState(onNextStep)
    val currentOnPreviousStep by rememberUpdatedState(onPreviousStep)
    val currentOnRepeatStep by rememberUpdatedState(onRepeatStep)
    val currentOnQuestion by rememberUpdatedState(onQuestion)
    var text by rememberSaveable { mutableStateOf("") }
    var partialText by remember { mutableStateOf("") }
    var permissionDenied by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val manager = remember(context) {
        SpeechManager(
            context,
            onPartialText = { partialText = it },
            onFinalText = { result ->
                text = listOf(text, result.trim()).filter { it.isNotBlank() }.joinToString(" ")
                partialText = ""
            },
            onRecognizedText = { result ->
                handleVoiceCommand(
                    result,
                    onNextStep = currentOnNextStep,
                    onPreviousStep = currentOnPreviousStep,
                    onRepeatStep = currentOnRepeatStep
                )
                currentOnQuestion(result)
            },
            onLoading = { loading = it },
            onError = { error = true }
        )
    }

    SideEffect {
        manager.setPaused(isSpeaking)
    }

    fun startIfAllowed() {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            permissionDenied = false
            error = false
            manager.start()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionDenied = !granted
        if (granted) startIfAllowed()
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startIfAllowed()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(lifecycleOwner, manager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> startIfAllowed()
                Lifecycle.Event.ON_STOP -> manager.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            manager.shutdown()
        }
    }

    val displayedText = listOf(text, partialText).filter { it.isNotBlank() }.joinToString(" ")
    Text(text = stringResource(R.string.speech_result, displayedText))
    if (permissionDenied) {
        Text(text = stringResource(R.string.speech_permission_denied))
    } else if (error) {
        Text(text = stringResource(R.string.speech_error))
    } else if (loading) {
        Text(text = stringResource(R.string.speech_preparing))
    }
    if (permissionDenied || error) {
        Button(onClick = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                startIfAllowed()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }) {
            Text(text = stringResource(R.string.speech_retry))
        }
    }
}