package com.glasspad.app.input

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Tactile feedback engine using VibrationEffect.Composition on API 30+
 * with clean fallback effects for API 26-29 devices.
 */
class HapticsEngine(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val clickEffect: VibrationEffect?
    private val thudEffect: VibrationEffect?
    private val tickEffect: VibrationEffect?

    init {
        clickEffect = buildEffect(
            primitive = VibrationEffect.Composition.PRIMITIVE_CLICK,
            scale = 0.72f,
            api29Predefined = VibrationEffect.EFFECT_CLICK,
            fallbackMs = 14L,
            fallbackAmp = 140,
        )
        thudEffect = buildThudEffect()
        tickEffect = buildEffect(
            primitive = VibrationEffect.Composition.PRIMITIVE_TICK,
            scale = 0.45f,
            api29Predefined = VibrationEffect.EFFECT_TICK,
            fallbackMs = 8L,
            fallbackAmp = 85,
        )
    }

    fun buttonPress() {
        play(clickEffect)
    }

    fun comboThud() {
        play(thudEffect)
    }

    fun detentTick() {
        play(tickEffect)
    }

    private fun play(effect: VibrationEffect?) {
        val v = vibrator ?: return
        if (effect == null || !v.hasVibrator()) return
        try {
            v.vibrate(effect)
        } catch (_: SecurityException) {
            // Device may restrict vibration without permission on some OEM builds.
        }
    }

    private fun buildEffect(
        primitive: Int,
        scale: Float,
        api29Predefined: Int,
        fallbackMs: Long,
        fallbackAmp: Int,
    ): VibrationEffect? {
        val v = vibrator ?: return null
        if (!v.hasVibrator()) return null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            v.areAllPrimitivesSupported(primitive)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(primitive, scale)
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return VibrationEffect.createPredefined(api29Predefined)
        }
        return VibrationEffect.createOneShot(fallbackMs, fallbackAmp)
    }

    private fun buildThudEffect(): VibrationEffect? {
        val v = vibrator ?: return null
        if (!v.hasVibrator()) return null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            v.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_THUD,
                VibrationEffect.Composition.PRIMITIVE_CLICK,
            )
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.48f, 38)
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.65f, 34)
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        }
        return VibrationEffect.createOneShot(28L, 220)
    }
}
