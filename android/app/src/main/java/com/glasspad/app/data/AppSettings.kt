package com.glasspad.app.data

import android.content.Context

enum class ControllerProtocol {
    XBOX_XINPUT,
    DS4_GYRO,
}

data class AppSettings(
    val stickDeadzone: Float = 0.12f,
    val curveExponent: Float = 1.65f,
    val bezelGlowIntensity: Float = 0.42f,
    val depth3d: Float = 0.85f,
    val protocol: ControllerProtocol = ControllerProtocol.XBOX_XINPUT,
    val hapticsEnabled: Boolean = true,
    val volBumpersEnabled: Boolean = true,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val protoRaw = prefs.getString(KEY_PROTOCOL, ControllerProtocol.XBOX_XINPUT.name)
        val protocol = runCatching { ControllerProtocol.valueOf(protoRaw ?: "") }
            .getOrDefault(ControllerProtocol.XBOX_XINPUT)
        return AppSettings(
            stickDeadzone = prefs.getFloat(KEY_DEADZONE, 0.12f).coerceIn(0.02f, 0.35f),
            curveExponent = prefs.getFloat(KEY_EXPONENT, 1.65f).coerceIn(1.0f, 2.8f),
            bezelGlowIntensity = prefs.getFloat(KEY_BEZEL_GLOW, 0.42f).coerceIn(0.0f, 1.0f),
            depth3d = prefs.getFloat(KEY_DEPTH_3D, 0.85f).coerceIn(0.0f, 1.0f),
            protocol = protocol,
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            volBumpersEnabled = prefs.getBoolean(KEY_VOL_BUMPERS, true),
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putFloat(KEY_DEADZONE, settings.stickDeadzone)
            .putFloat(KEY_EXPONENT, settings.curveExponent)
            .putFloat(KEY_BEZEL_GLOW, settings.bezelGlowIntensity)
            .putFloat(KEY_DEPTH_3D, settings.depth3d)
            .putString(KEY_PROTOCOL, settings.protocol.name)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_VOL_BUMPERS, settings.volBumpersEnabled)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "glasspad_settings"
        const val KEY_DEADZONE = "stick_deadzone"
        const val KEY_EXPONENT = "curve_exponent"
        const val KEY_BEZEL_GLOW = "bezel_glow"
        const val KEY_DEPTH_3D = "depth_3d"
        const val KEY_PROTOCOL = "controller_protocol"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_VOL_BUMPERS = "vol_bumpers_enabled"
    }
}
