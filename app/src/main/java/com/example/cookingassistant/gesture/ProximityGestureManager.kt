package com.example.cookingassistant.gesture

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log

class ProximityGestureManager(
    context: Context,
    private val onGesture: (ProximityGestureAction) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val proximitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val handler = Handler(Looper.getMainLooper())
    private val interpreter = ProximityGestureInterpreter()
    private var active = false

    val isAvailable: Boolean = proximitySensor != null

    private val holdRunnable = Runnable {
        val action = interpreter.onHoldTimeout(SystemClock.elapsedRealtime()) ?: return@Runnable
        dispatch(action)
    }

    private val singleWaveRunnable = Runnable {
        val action = interpreter.onSingleWaveTimeout(SystemClock.elapsedRealtime()) ?: return@Runnable
        dispatch(action)
    }

    fun start() {
        if (active || sensorManager == null || proximitySensor == null) return
        active = true
        interpreter.reset()
        sensorManager.registerListener(this, proximitySensor, SensorManager.SENSOR_DELAY_UI)
        Log.d("ProximityGesture", "Proximity sensor started")
    }

    fun stop() {
        if (!active) return
        active = false
        handler.removeCallbacks(holdRunnable)
        handler.removeCallbacks(singleWaveRunnable)
        sensorManager?.unregisterListener(this)
        interpreter.reset()
        Log.d("ProximityGesture", "Proximity sensor stopped")
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!active || event.sensor.type != Sensor.TYPE_PROXIMITY) return
        val maxRange = proximitySensor?.maximumRange ?: 5f
        val nearThreshold = minOf(maxRange, 5f)
        val isNear = event.values[0] < nearThreshold

        val result = interpreter.onProximityChanged(isNear, SystemClock.elapsedRealtime())
        if (result.cancelHoldCheck) handler.removeCallbacks(holdRunnable)
        if (result.cancelSingleWaveCheck) handler.removeCallbacks(singleWaveRunnable)
        if (result.scheduleHoldCheck) {
            handler.postDelayed(holdRunnable, ProximityGestureInterpreter.HOLD_THRESHOLD_MS)
        }
        if (result.scheduleSingleWaveCheck) {
            handler.postDelayed(
                singleWaveRunnable,
                ProximityGestureInterpreter.DOUBLE_WAVE_WINDOW_MS
            )
        }
        result.action?.let(::dispatch)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun dispatch(action: ProximityGestureAction) {
        Log.d("ProximityGesture", "Gesture detected: $action")
        onGesture(action)
    }
}
