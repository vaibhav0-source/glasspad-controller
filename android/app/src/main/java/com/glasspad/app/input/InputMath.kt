package com.glasspad.app.input

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Allocation-free radial deadzone and exponential response curve utilities.
 */
object InputMath {
    const val DEFAULT_STICK_DEADZONE = 0.12f
    const val DEFAULT_STICK_EXPONENT = 1.65f
    const val DEFAULT_STEER_DEADZONE = 0.05f
    const val DEFAULT_STEER_EXPONENT = 1.45f
    const val DEFAULT_TRIGGER_DEADZONE = 0.04f

    /**
     * Applies a radial deadzone followed by an exponential curve to a 2D stick vector.
     * Writes the normalized result into [outXY] (`outXY[0] = x`, `outXY[1] = y`) to avoid allocations.
     */
    fun applyRadialCurve(
        rawX: Float,
        rawY: Float,
        deadzone: Float = DEFAULT_STICK_DEADZONE,
        exponent: Float = DEFAULT_STICK_EXPONENT,
        outXY: FloatArray,
    ) {
        val magnitude = sqrt(rawX * rawX + rawY * rawY)
        if (magnitude <= deadzone || magnitude < 1e-5f) {
            outXY[0] = 0f
            outXY[1] = 0f
            return
        }
        val clampedMag = if (magnitude > 1f) 1f else magnitude
        val rescaled = ((clampedMag - deadzone) / (1f - deadzone)).coerceIn(0f, 1f)
        val curved = rescaled.pow(exponent)
        val scale = curved / magnitude
        outXY[0] = (rawX * scale).coerceIn(-1f, 1f)
        outXY[1] = (rawY * scale).coerceIn(-1f, 1f)
    }

    /**
     * Applies a symmetric deadzone and exponential curve to a 1D signed axis in `[-1f, 1f]`.
     */
    fun applyAxisCurve(
        raw: Float,
        deadzone: Float = DEFAULT_STEER_DEADZONE,
        exponent: Float = DEFAULT_STEER_EXPONENT,
    ): Float {
        val mag = abs(raw)
        if (mag <= deadzone) return 0f
        val clamped = if (mag > 1f) 1f else mag
        val rescaled = ((clamped - deadzone) / (1f - deadzone)).coerceIn(0f, 1f)
        val curved = rescaled.pow(exponent)
        return if (raw < 0f) -curved else curved
    }

    /**
     * Applies a deadzone to an unsigned analog trigger `[0f, 1f]`.
     */
    fun applyTriggerCurve(
        raw: Float,
        deadzone: Float = DEFAULT_TRIGGER_DEADZONE,
    ): Float {
        if (raw <= deadzone) return 0f
        return ((raw - deadzone) / (1f - deadzone)).coerceIn(0f, 1f)
    }
}
