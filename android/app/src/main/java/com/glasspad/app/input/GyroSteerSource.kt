package com.glasspad.app.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Pitch-compensated landscape tilt steering source driven by Sensor.TYPE_GRAVITY (with accelerometer fallback).
 * Updates ControllerState directly with zero allocations per sensor event.
 */
class GyroSteerSource(
    context: Context,
    private val state: ControllerState,
) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gravitySensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var registered = false
    private var displayRotation = Surface.ROTATION_90
    private var filteredRaw = 0f

    fun setDisplayRotation(rotation: Int) {
        displayRotation = rotation
    }

    fun start() {
        if (registered || gravitySensor == null || sensorManager == null) return
        registered = sensorManager.registerListener(this, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        if (!registered || sensorManager == null) return
        sensorManager.unregisterListener(this)
        registered = false
        filteredRaw = 0f
        state.gyroSteer = 0f
        if (!state.steerTouchActive) {
            state.steer = 0f
            state.notifyChanged()
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!state.gyroEnabled || !state.hasSubModes || state.gtaMode != GtaMode.DRIVING) {
            return
        }
        val gx = event.values[0]
        val gy = event.values[1]
        val gz = event.values[2]

        val tiltAxis = if (displayRotation == Surface.ROTATION_270) -gy else gy
        val pitchMag = sqrt(gx * gx + gz * gz).coerceAtLeast(1.0f)
        val angleRad = atan2(tiltAxis, pitchMag)
        val normalized = (angleRad / MAX_STEER_ANGLE_RAD).coerceIn(-1f, 1f)

        filteredRaw += (normalized - filteredRaw) * SMOOTHING_ALPHA
        val cfg = state.settings
        val curved = InputMath.applyAxisCurve(
            raw = filteredRaw,
            deadzone = (cfg.stickDeadzone * 0.5f).coerceIn(0.02f, 0.16f),
            exponent = cfg.curveExponent.coerceIn(1.0f, 2.5f),
        )
        state.gyroSteer = curved
        if (!state.steerTouchActive) {
            state.steer = curved
            state.notifyChanged()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val MAX_STEER_ANGLE_RAD = 0.56f
        const val SMOOTHING_ALPHA = 0.28f
    }
}
