package com.example.cookingassistant.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class TtsManager(context: Context, private val onSpeakingChanged: (Boolean) -> Unit) {

    private val handler = Handler(Looper.getMainLooper())
    private var isInitializing = true
    private var isReady = false
    private var isShutdown = false
    private var pendingText: String? = null
    private var nextId = 0
    private var currentId: String? = null

    private val tts = TextToSpeech(context.applicationContext) { status ->
        handler.post {
            if (!isShutdown) {
                initialize(status)
            }
        }
    }

    private fun initialize(status: Int) {
        isInitializing = false
        if (status != TextToSpeech.SUCCESS) {
            pendingText = null
            onSpeakingChanged(false)
            Log.e("TtsManager", "TTS initialization failed")
            return
        }

        val languageStatus = tts.setLanguage(Locale.forLanguageTag("pl-PL"))
        if (languageStatus < TextToSpeech.LANG_AVAILABLE) {
            pendingText = null
            onSpeakingChanged(false)
            Log.w("TtsManager", "Polish voice unavailable: $languageStatus")
            return
        }

        isReady = true
        val listenerStatus = tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) = Unit

            override fun onDone(utteranceId: String) {
                finishSpeaking(utteranceId)
            }

            override fun onError(utteranceId: String) {
                Log.e("TtsManager", "TTS playback failed")
                finishSpeaking(utteranceId)
            }

            override fun onStop(utteranceId: String, interrupted: Boolean) {
                finishSpeaking(utteranceId)
            }
        })
        if (listenerStatus == TextToSpeech.ERROR) {
            isReady = false
            pendingText = null
            onSpeakingChanged(false)
            Log.e("TtsManager", "Could not observe TTS playback")
            return
        }
        Log.d("TtsManager", "TTS ready")
        val text = pendingText
        pendingText = null
        if (text != null) {
            speak(text)
        }
    }

    fun speak(text: String) {
        if (isShutdown) {
            Log.w("TtsManager", "TTS already shut down")
            return
        }
        if (isInitializing) {
            onSpeakingChanged(true)
            if (pendingText == null) {
                Log.d("TtsManager", "TTS not ready; waiting")
            }
            pendingText = text
            return
        }
        if (!isReady) {
            Log.w("TtsManager", "TTS unavailable")
            onSpeakingChanged(false)
            return
        }

        val utteranceId = (++nextId).toString()
        currentId = utteranceId
        onSpeakingChanged(true)
        val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            Log.e("TtsManager", "TTS speak failed")
            currentId = null
            onSpeakingChanged(false)
        }
    }

    private fun finishSpeaking(utteranceId: String) {
        handler.post {
            if (!isShutdown && currentId == utteranceId) {
                currentId = null
                onSpeakingChanged(false)
            }
        }
    }

    fun stop() {
        pendingText = null
        currentId = null
        onSpeakingChanged(false)
        if (isReady && !isShutdown && tts.stop() == TextToSpeech.ERROR) {
            Log.w("TtsManager", "TTS stop failed")
        }
    }

    fun shutdown() {
        if (isShutdown) {
            return
        }
        stop()
        isShutdown = true
        isReady = false
        isInitializing = false
        handler.removeCallbacksAndMessages(null)
        tts.shutdown()
    }
}
