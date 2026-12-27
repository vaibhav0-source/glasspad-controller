package com.glasspad.app.input

import android.os.SystemClock
import androidx.compose.runtime.mutableLongStateOf
import com.glasspad.app.data.AppSettings
import com.glasspad.app.data.LayoutProfile
import com.glasspad.app.data.ThemeKey

enum class GtaMode {
    ON_FOOT,
    DRIVING,
}

/**
 * Bitmask definitions for standard controller buttons (supports simultaneous combos with zero allocation).
 */
object Buttons {
    const val A = 1 shl 0
    const val B = 1 shl 1
    const val X = 1 shl 2
    const val Y = 1 shl 3
    const val LB = 1 shl 4
    const val RB = 1 shl 5
    const val L3 = 1 shl 6
    const val R3 = 1 shl 7
    const val DPAD_UP = 1 shl 8
    const val DPAD_DOWN = 1 shl 9
    const val DPAD_LEFT = 1 shl 10
    const val DPAD_RIGHT = 1 shl 11
    const val VIEW = 1 shl 12
    const val MENU = 1 shl 13
    const val TOUCHPAD = 1 shl 14
    const val LT_DIGITAL = 1 shl 15
    const val RT_DIGITAL = 1 shl 16
}

/**
 * 4-bit directional mask used to render live active arms inside physical D-Pad controls.
 */
object DpadBits {
    const val UP = 1 shl 0
    const val DOWN = 1 shl 1
    const val LEFT = 1 shl 2
    const val RIGHT = 1 shl 3
}

object BezelEdge {
    const val LEFT = 0
    const val RIGHT = 1
    const val TOP = 2
    const val BOTTOM = 3
    const val COUNT = 4
}

/**
 * Pre-allocated mutable controller state updated directly from MotionEvent, sensors, and hardware keys.
 * A single monotonic [version] counter triggers Compose Canvas redraws without allocating objects per frame.
 */
class ControllerState {
    companion object {
        const val MAX_ZONES = 64
    }

    val version = mutableLongStateOf(0L)

    @Volatile
    var settings: AppSettings = AppSettings()

    @Volatile
    var themeKey: ThemeKey = ThemeKey.CRIMSON

    @Volatile
    var hasSubModes: Boolean = false

    @Volatile
    var gtaMode: GtaMode = GtaMode.ON_FOOT

    @Volatile
    var gyroEnabled: Boolean = false

    // Digital button masks separated by source so touch releases cannot cancel hardware LB/RB.
    var touchButtonsMask: Int = 0
    var hardwareButtonsMask: Int = 0
    val buttonsMask: Int
        get() = touchButtonsMask or hardwareButtonsMask

    // Analog triggers [0f..1f]
    var lt: Float = 0f
    var rt: Float = 0f
    var cruiseLocked: Boolean = false

    // Left thumbstick (LS / MOVE)
    var moveX: Float = 0f
    var moveY: Float = 0f
    var moveActive: Boolean = false
    var moveOriginX: Float = 0f
    var moveOriginY: Float = 0f
    var moveThumbX: Float = 0f
    var moveThumbY: Float = 0f
    var moveZoneIndex: Int = -1

    // Right thumbstick (RS / LOOK)
    var lookX: Float = 0f
    var lookY: Float = 0f
    var lookActive: Boolean = false
    var lookOriginX: Float = 0f
    var lookOriginY: Float = 0f
    var lookThumbX: Float = 0f
    var lookThumbY: Float = 0f
    var lookZoneIndex: Int = -1

    // Driving steering [-1f..1f]
    var steer: Float = 0f
    var steerTouchActive: Boolean = false
    var gyroSteer: Float = 0f

    // Per-zone dynamic runtime state (indexed into ActiveLayout.zones)
    val zonePressed = BooleanArray(MAX_ZONES)
    val zoneValue = FloatArray(MAX_ZONES)
    val zoneDpadMask = IntArray(MAX_ZONES)

    // Smooth physical 3D press animation interpolation [0f = raised, 1f = fully depressed]
    val zonePressAnim = FloatArray(MAX_ZONES)
    var homePressed: Boolean = false

    // Bezel-edge glow timestamps (uptimeMillis) and accent tones
    val edgePulseMs = LongArray(BezelEdge.COUNT)
    val edgePulseTone = IntArray(BezelEdge.COUNT)

    // Callbacks hosted by ControllerScreen
    var onHomeRequested: (() -> Unit)? = null
    var onGtaModeChanged: ((GtaMode) -> Unit)? = null
    var onGyroToggled: ((Boolean) -> Unit)? = null

    private val telemetryBuilder = StringBuilder(112)

    fun bindProfile(profile: LayoutProfile) {
        themeKey = profile.themeKey
        hasSubModes = profile.hasSubModes
        gtaMode = GtaMode.ON_FOOT
        gyroEnabled = false
        clearTouchInputs()
    }

    fun notifyChanged() {
        version.longValue = version.longValue + 1L
    }

    fun triggerEdgePulse(edge: Int, tone: Int = 0) {
        edgePulseMs[edge] = SystemClock.uptimeMillis()
        edgePulseTone[edge] = tone
    }

    fun clearTouchInputs() {
        touchButtonsMask = 0
        lt = 0f
        rt = 0f
        cruiseLocked = false
        moveX = 0f
        moveY = 0f
        moveActive = false
        moveZoneIndex = -1
        lookX = 0f
        lookY = 0f
        lookActive = false
        lookZoneIndex = -1
        steerTouchActive = false
        steer = if (gyroEnabled) gyroSteer else 0f
        homePressed = false
        for (i in 0 until MAX_ZONES) {
            zonePressed[i] = false
            zoneValue[i] = 0f
            zoneDpadMask[i] = 0
        }
        notifyChanged()
    }

    fun buildActiveSummary(): String {
        telemetryBuilder.setLength(0)
        val mask = buttonsMask
        appendFlag(mask, Buttons.A, if (themeKey == ThemeKey.DUALSENSE) "×" else "A")
        appendFlag(mask, Buttons.B, if (themeKey == ThemeKey.DUALSENSE) "○" else "B")
        appendFlag(mask, Buttons.X, if (themeKey == ThemeKey.DUALSENSE) "□" else "X")
        appendFlag(mask, Buttons.Y, if (themeKey == ThemeKey.DUALSENSE) "△" else "Y")
        appendFlag(mask, Buttons.LB, if (themeKey == ThemeKey.DUALSENSE) "L1" else "LB")
        appendFlag(mask, Buttons.RB, if (themeKey == ThemeKey.DUALSENSE) "R1" else "RB")
        appendFlag(mask, Buttons.L3, "L3")
        appendFlag(mask, Buttons.R3, "R3")
        appendFlag(mask, Buttons.DPAD_UP, "UP")
        appendFlag(mask, Buttons.DPAD_DOWN, "DN")
        appendFlag(mask, Buttons.DPAD_LEFT, "LF")
        appendFlag(mask, Buttons.DPAD_RIGHT, "RT")
        appendFlag(mask, Buttons.VIEW, if (themeKey == ThemeKey.DUALSENSE) "CREATE" else "VIEW")
        appendFlag(mask, Buttons.MENU, if (themeKey == ThemeKey.DUALSENSE) "OPT" else "MENU")
        appendFlag(mask, Buttons.TOUCHPAD, "PAD")

        val ltLabel = if (themeKey == ThemeKey.DUALSENSE) "L2" else "LT"
        val rtLabel = if (themeKey == ThemeKey.DUALSENSE) "R2" else "RT"
        if (lt > 0.01f) appendAxis(ltLabel, lt)
        if (rt > 0.01f) appendAxis(if (cruiseLocked) "$rtLabel*" else rtLabel, rt)

        if (hasSubModes && gtaMode == GtaMode.DRIVING) {
            if (steer > 0.02f || steer < -0.02f) appendSignedAxis("STR", steer)
        } else {
            if (moveX > 0.02f || moveX < -0.02f || moveY > 0.02f || moveY < -0.02f) {
                if (telemetryBuilder.isNotEmpty()) telemetryBuilder.append(" · ")
                telemetryBuilder.append("LS(")
                appendTwoDecimals(moveX)
                telemetryBuilder.append(',')
                appendTwoDecimals(moveY)
                telemetryBuilder.append(')')
            }
            if (lookX > 0.02f || lookX < -0.02f || lookY > 0.02f || lookY < -0.02f) {
                if (telemetryBuilder.isNotEmpty()) telemetryBuilder.append(" · ")
                telemetryBuilder.append("RS(")
                appendTwoDecimals(lookX)
                telemetryBuilder.append(',')
                appendTwoDecimals(lookY)
                telemetryBuilder.append(')')
            }
        }
        return telemetryBuilder.toString()
    }

    private fun appendFlag(mask: Int, bit: Int, label: String) {
        if ((mask and bit) != 0) {
            if (telemetryBuilder.isNotEmpty()) telemetryBuilder.append(" · ")
            telemetryBuilder.append(label)
        }
    }

    private fun appendAxis(label: String, value: Float) {
        if (telemetryBuilder.isNotEmpty()) telemetryBuilder.append(" · ")
        telemetryBuilder.append(label).append(' ')
        val pct = (value * 100f).toInt().coerceIn(0, 100)
        telemetryBuilder.append(pct).append('%')
    }

    private fun appendSignedAxis(label: String, value: Float) {
        if (telemetryBuilder.isNotEmpty()) telemetryBuilder.append(" · ")
        telemetryBuilder.append(label).append(' ')
        appendTwoDecimals(value)
    }

    private fun appendTwoDecimals(value: Float) {
        val scaled = (value * 100f).toInt().coerceIn(-100, 100)
        if (scaled < 0) telemetryBuilder.append('-')
        val absVal = if (scaled < 0) -scaled else scaled
        telemetryBuilder.append(absVal / 100).append('.')
        val frac = absVal % 100
        if (frac < 10) telemetryBuilder.append('0')
        telemetryBuilder.append(frac)
    }
}
