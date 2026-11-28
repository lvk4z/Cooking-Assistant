package com.example.cookingassistant.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import org.json.JSONException
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.io.IOException
import java.util.concurrent.Executors

class SpeechManager(
    private val context: Context,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onRecognizedText: (String) -> Unit,
    private val onLoading: (Boolean) -> Unit,
    private val onError: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var speechService: SpeechService? = null
    private var loading = false
    private var active = false
    private var paused = false
    private var disposed = false
    private var session = 0

    fun start() {
        if (active || disposed) return
        active = true
        if (model != null) {
            startListening()
        } else if (!loading) {
            loading = true
            onLoading(true)
            modelExecutor.execute {
                try {
                    val path = StorageService.sync(context.applicationContext, "model-pl", "voice-model")
                    val loadedModel = Model(path)
                    handler.post {
                        loading = false
                        if (disposed) {
                            loadedModel.close()
                        } else {
                            model = loadedModel
                            onLoading(false)
                            if (active) startListening()
                        }
                    }
                } catch (error: IOException) {
                    handler.post {
                        loading = false
                        if (!disposed) {
                            onLoading(false)
                            Log.e("SpeechManager", "Could not load voice model", error)
                            if (active) {
                                active = false
                                onError()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun startListening() {
        if (paused) return
        val loadedModel = model ?: return
        val currentSession = ++session
        try {
            val newRecognizer = Recognizer(loadedModel, 16000f)
            recognizer = newRecognizer
            val service = SpeechService(newRecognizer, 16000f)
            speechService = service
            val started = service.startListening(object : RecognitionListener {
                override fun onPartialResult(hypothesis: String) {
                    if (active && !paused && session == currentSession) {
                        readText(hypothesis, "partial")?.let(onPartialText)
                    }
                }

                override fun onResult(hypothesis: String) {
                    if (!active || paused || session != currentSession) return
                    val text = readText(hypothesis, "text") ?: return
                    onPartialText("")
                    if (text.isNotBlank()) {
                        onFinalText(text)
                        onRecognizedText(text)
                    }
                }

                override fun onFinalResult(hypothesis: String) = Unit
                override fun onTimeout() = Unit

                override fun onError(error: Exception) {
                    if (active && session == currentSession) {
                        Log.e("SpeechManager", "Voice recognition failed", error)
                        stop()
                        onError()
                    }
                }
            })
            if (!started) {
                Log.e("SpeechManager", "Voice recognition already started")
                stop()
                onError()
                return
            }
            Log.d("SpeechManager", "Listening started")
        } catch (error: IOException) {
            Log.e("SpeechManager", "Could not start microphone", error)
            stop()
            onError()
        } catch (error: SecurityException) {
            Log.e("SpeechManager", "Microphone permission unavailable", error)
            stop()
            onError()
        }
    }

    private fun readText(result: String, key: String): String? {
        return try {
            JSONObject(result).getString(key)
        } catch (error: JSONException) {
            Log.e("SpeechManager", "Invalid recognition result", error)
            stop()
            onError()
            null
        }
    }

    fun setPaused(value: Boolean) {
        if (paused == value) return
        paused = value
        if (value) {
            stopListening()
        } else if (active && speechService == null) {
            startListening()
        }
    }

    fun stop() {
        active = false
        stopListening()
    }

    private fun stopListening() {
        session++
        if (speechService != null) Log.d("SpeechManager", "Listening stopped")
        speechService?.cancel()
        speechService?.shutdown()
        speechService = null
        recognizer?.close()
        recognizer = null
        onPartialText("")
    }

    fun shutdown() {
        if (disposed) return
        stop()
        disposed = true
        model?.close()
        model = null
    }

    companion object {
        private val modelExecutor = Executors.newSingleThreadExecutor()
    }
}
