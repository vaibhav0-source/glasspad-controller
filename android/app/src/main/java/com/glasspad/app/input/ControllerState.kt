package com.glasspad.app.input

import android.os.SystemClock
import androidx.compose.runtime.mutableLongStateOf

enum class GameProfile {
    QUEENS_CRIMSON,
    VINEWOOD_DUSK,
}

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
    const val MAP = 1 shl 10
    const val PAUSE = 1 shl 11
}

/**
 * Screen-edge bezel glow indices.
 */
object BezelEdge {
    const val LEFT = 0
    const val RIGHT = 1
    const val TOP = 2
    const val BOTTOM = 3
    const val COUNT = 4
}

/**
 * Pre-allocated mutable controller state updated directly from MotionEvent, sensors, and hardware keys.
 * A single monotonic [version] state triggers Compose Canvas redraws without allocating objects per frame.
 */
class ControllerState {
    val version = mutableLongStateOf(0L)

    @Volatile
    var profile: GameProfile = GameProfile.QUEENS_CRIMSON

    @Volatile
    var gtaMode: GtaMode = GtaMode.ON_FOOT

    @Volatile
    var gyroEnabled: Boolean = false

    // Digital button masks separated by source so releasing a touch combo cannot clear hardware LB/RB.
    var touchButtonsMask: Int = 0
    var hardwareButtonsMask: Int = 0
    val buttonsMask: Int
        get() = touchButtonsMask or hardwareButtonsMask

    // Analog triggers [0f..1f]
    var lt: Float = 0f
    var rt: Float = 0f
    var cruiseLocked: Boolean = false

    // Left floating thumbstick (normalized after radial deadzone + curve)
    var moveX: Float = 0f
    var moveY: Float = 0f
    var moveActive: Boolean = false
    var moveOriginX: Float = 0f
    var moveOriginY: Float = 0f
    var moveThumbX: Float = 0f
    var moveThumbY: Float = 0f

    // Right Look pad (GTA On Foot)
    var lookX: Float = 0f
    var lookY: Float = 0f
    var lookActive: Boolean = false
    var lookOriginX: Float = 0f
    var lookOriginY: Float = 0f
    var lookThumbX: Float = 0f
    var lookThumbY: Float = 0f

    // Driving steering [-1f..1f]
    var steer: Float = 0f
    var steerTouchActive: Boolean = false
    var gyroSteer: Float = 0f

    // Per-zone pressed states for crisp visual highlights (indexed by ZoneId)
    val zonePressed = BooleanArray(ZoneId.COUNT)
    val zoneValue = FloatArray(ZoneId.COUNT)

    // Bezel-edge glow timestamps (uptimeMillis) and accent flags (0 = primary, 1 = secondary, 2 = white/neutral)
    val edgePulseMs = LongArray(BezelEdge.COUNT)
    val edgePulseTone = IntArray(BezelEdge.COUNT)

    // Mode switch callbacks set by UI host
    var onProfileChanged: ((GameProfile) -> Unit)? = null
    var onGtaModeChanged: ((GtaMode) -> Unit)? = null
    var onGyroToggled: ((Boolean) -> Unit)? = null

    private val telemetryBuilder = StringBuilder(96)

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
        lookX = 0f
        lookY = 0f
        lookActive = false
        steerTouchActive = false
        steer = if (gyroEnabled) gyroSteer else 0f
        for (i in zonePressed.indices) {
            zonePressed[i] = false
            zoneValue[i] = 0f
        }
        notifyChanged()
    }

    /**
     * Compact offline test readout built into a reusable buffer.
     */
    fun buildActiveSummary(): String {
        telemetryBuilder.setLength(0)
        val mask = buttonsMask
        appendFlag(mask, Buttons.A, "A")
        appendFlag(mask, Buttons.B, "B")
        appendFlag(mask, Buttons.X, "X")
        appendFlag(mask, Buttons.Y, "Y")
        appendFlag(mask, Buttons.LB, "LB")
        appendFlag(mask, Buttons.RB, "RB")
        appendFlag(mask, Buttons.L3, "L3")
        appendFlag(mask, Buttons.R3, "R3")
        appendFlag(mask, Buttons.DPAD_UP, "UP")
        appendFlag(mask, Buttons.DPAD_DOWN, "DN")
        appendFlag(mask, Buttons.MAP, "MAP")
        appendFlag(mask, Buttons.PAUSE, "PAUSE")

        if (lt > 0.01f) appendAxis("LT", lt)
        if (rt > 0.01f) appendAxis(if (cruiseLocked) "RT*" else "RT", rt)

        if (profile == GameProfile.VINEWOOD_DUSK && gtaMode == GtaMode.DRIVING) {
            if (steer > 0.02f || steer < -0.02f) appendSignedAxis("STR", steer)
        } else {
            if (moveX > 0.02f || moveX < -0.02f || moveY > 0.02f || moveY < -0.02f) {
                if (telemetryBuilder.isNotEmpty()) telemetryBuilder.append(" · ")
                telemetryBuilder.append("L(")
                appendTwoDecimals(moveX)
                telemetryBuilder.append(',')
                appendTwoDecimals(moveY)
                telemetryBuilder.append(')')
            }
            if (lookActive && (lookX > 0.02f || lookX < -0.02f || lookY > 0.02f || lookY < -0.02f)) {
                if (telemetryBuilder.isNotEmpty()) telemetryBuilder.append(" · ")
                telemetryBuilder.append("R(")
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
        appendPercent(value)
    }

    private fun appendSignedAxis(label: String, value: Float) {
        if (telemetryBuilder.isNotEmpty()) telemetryBuilder.append(" · ")
        telemetryBuilder.append(label).append(' ')
        appendTwoDecimals(value)
    }

    private fun appendPercent(value: Float) {
        val pct = (value * 100f).toInt().coerceIn(0, 100)
        telemetryBuilder.append(pct).append('%')
    }

    private fun appendTwoDecimals(value: Float) {
        val scaled = (value * 100f).toInt().coerceIn(-100, 100)
        if (scaled < 0) telemetryBuilder.append('-')
        val absVal = if (scaled < 0) -scaled else scaled
        val whole = absVal / 100
        val frac = absVal % 100
        telemetryBuilder.append(whole).append('.')
        if (frac < 10) telemetryBuilder.append('0')
        telemetryBuilder.append(frac)
    }
}

/**
 * Flat integer IDs for zero-allocation hit-testing and draw lookup.
 */
object ZoneId {
    // Shared top bar
    const val PROFILE_SWITCH = 0
    const val GTA_MODE_TOGGLE = 1

    // Spider-Man: Queens Crimson
    const val SM_MOVE_PAD = 2
    const val SM_L3 = 3
    const val SM_LT_AIM = 4
    const val SM_RT_SWING = 5
    const val SM_RB_GADGET = 6
    const val SM_X_ATTACK = 7
    const val SM_A_JUMP = 8
    const val SM_B_DODGE = 9
    const val SM_Y_STRIKE = 10
    const val SM_COMBO_FINISHER = 11
    const val SM_COMBO_YANK = 12
    const val SM_COMBO_SUIT = 13
    const val SM_TOP_SCAN = 14
    const val SM_TOP_HEAL = 15
    const val SM_TOP_CAM = 16
    const val SM_TOP_MAP = 17
    const val SM_TOP_PAUSE = 18

    // GTA V: On Foot
    const val GTA_MOVE_PAD = 19
    const val GTA_LT_AIM = 20
    const val GTA_LB_WEAPON = 21
    const val GTA_LOOK_PAD = 22
    const val GTA_A_SPRINT = 23
    const val GTA_X_JUMP = 24
    const val GTA_B_RELOAD = 25
    const val GTA_RB_COVER = 26
    const val GTA_Y_ENTER = 27
    const val GTA_COMBO_SPECIAL = 28

    // GTA V: Driving
    const val DRV_LT_BRAKE = 29
    const val DRV_STEER_BAR = 30
    const val DRV_GYRO_TOGGLE = 31
    const val DRV_RT_GAS = 32
    const val DRV_RB_HANDBRAKE = 33
    const val DRV_COMBO_DRIVEBY = 34
    const val DRV_L3_HORN = 35
    const val DRV_Y_EXIT = 36

    const val COUNT = 37
}
