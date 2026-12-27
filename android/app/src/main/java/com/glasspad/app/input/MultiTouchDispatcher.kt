package com.glasspad.app.input

import android.view.MotionEvent
import com.glasspad.app.data.ControlKind
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Zero-allocation multi-touch dispatcher operating on [ActiveLayout]'s flat zone pool.
 * Supports up to [MAX_POINTERS] simultaneous fingers (5+ guaranteed without dropping presses),
 * continuous 8-way D-Pad sliding, floating/fixed sticks, cruise-lock sliders, and multi-function combos.
 */
class MultiTouchDispatcher(
    private val state: ControllerState,
    private val layout: ActiveLayout,
    private val haptics: HapticsEngine,
) {
    private val pointerActive = BooleanArray(MAX_POINTERS)
    private val pointerZoneIndex = IntArray(MAX_POINTERS) { -1 }
    private val pointerCurX = FloatArray(MAX_POINTERS)
    private val pointerCurY = FloatArray(MAX_POINTERS)

    // Pre-allocated scratch buffer for radial stick output.
    private val stickScratch = FloatArray(2)

    fun reset() {
        for (i in 0 until MAX_POINTERS) {
            pointerActive[i] = false
            pointerZoneIndex[i] = -1
        }
        state.clearTouchInputs()
    }

    fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                val id = event.getPointerId(idx)
                if (id in 0 until MAX_POINTERS) {
                    handlePointerDown(id, event.getX(idx), event.getY(idx))
                }
            }

            MotionEvent.ACTION_MOVE -> {
                val count = event.pointerCount
                var dirty = false
                for (i in 0 until count) {
                    val id = event.getPointerId(i)
                    if (id in 0 until MAX_POINTERS && pointerActive[id]) {
                        if (handlePointerMove(id, event.getX(i), event.getY(i))) {
                            dirty = true
                        }
                    }
                }
                if (dirty) {
                    recomputeDerivedOutputs()
                    state.notifyChanged()
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_POINTER_UP -> {
                val idx = event.actionIndex
                val id = event.getPointerId(idx)
                if (id in 0 until MAX_POINTERS) {
                    handlePointerUp(id)
                }
            }

            MotionEvent.ACTION_CANCEL -> {
                reset()
            }
        }
        return true
    }

    private fun handlePointerDown(pointerId: Int, x: Float, y: Float) {
        // 1. Chrome controls first (never intercepted by sticks or triggers)
        if (layout.containsHome(x, y)) {
            if (state.settings.hapticsEnabled) haptics.detentTick()
            state.homePressed = true
            state.triggerEdgePulse(BezelEdge.TOP, 2)
            state.notifyChanged()
            pointerActive[pointerId] = true
            pointerZoneIndex[pointerId] = SPECIAL_HOME
            return
        }

        if (layout.containsModeToggle(x, y)) {
            val mid = (layout.modeLeft + layout.modeRight) * 0.5f
            val next = if (x < mid) GtaMode.ON_FOOT else GtaMode.DRIVING
            if (next != state.gtaMode) {
                if (state.settings.hapticsEnabled) haptics.detentTick()
                state.triggerEdgePulse(BezelEdge.TOP, 1)
                reset()
                state.gtaMode = next
                layout.rebuildHitOrder(next)
                state.onGtaModeChanged?.invoke(next)
                state.notifyChanged()
            }
            return
        }

        if (layout.containsGyroToggle(x, y)) {
            val enabled = !state.gyroEnabled
            state.gyroEnabled = enabled
            if (!enabled && !state.steerTouchActive) {
                state.steer = 0f
            }
            if (state.settings.hapticsEnabled) haptics.detentTick()
            state.triggerEdgePulse(BezelEdge.BOTTOM, 1)
            state.onGyroToggled?.invoke(enabled)
            state.notifyChanged()
            return
        }

        // 2. Active layout controls in priority order
        val zoneIdx = hitTest(x, y)
        pointerActive[pointerId] = true
        pointerZoneIndex[pointerId] = zoneIdx
        pointerCurX[pointerId] = x
        pointerCurY[pointerId] = y

        if (zoneIdx < 0) return
        val z = layout.zones[zoneIdx]

        when (z.kind) {
            ControlKind.BUTTON,
            ControlKind.TOUCHPAD -> {
                if (state.settings.hapticsEnabled) haptics.buttonPress()
                state.triggerEdgePulse(z.edge, z.tone)
            }

            ControlKind.COMBO -> {
                if (state.settings.hapticsEnabled) haptics.comboThud()
                state.triggerEdgePulse(z.edge, z.tone)
            }

            ControlKind.DPAD -> {
                if (state.settings.hapticsEnabled) haptics.detentTick()
                state.triggerEdgePulse(z.edge, z.tone)
            }

            ControlKind.SLIDER_Y -> {
                if (z.hasAnalogLt && !z.cruiseNotch && state.cruiseLocked) {
                    state.cruiseLocked = false
                }
                if (z.cruiseNotch) {
                    val normY = verticalSliderValue(z, y)
                    if (state.cruiseLocked && normY < CRUISE_LOCK_THRESHOLD) {
                        state.cruiseLocked = false
                    }
                }
                if (state.settings.hapticsEnabled) haptics.detentTick()
                state.triggerEdgePulse(z.edge, z.tone)
            }

            ControlKind.STEER_BAR -> {
                state.triggerEdgePulse(z.edge, z.tone)
            }

            ControlKind.STICK_LEFT -> {
                state.moveActive = true
                state.moveZoneIndex = zoneIdx
                state.moveOriginX = if (z.floating) x else z.centerX
                state.moveOriginY = if (z.floating) y else z.centerY
                state.moveThumbX = x
                state.moveThumbY = y
                state.triggerEdgePulse(BezelEdge.LEFT, z.tone)
            }

            ControlKind.STICK_RIGHT -> {
                state.lookActive = true
                state.lookZoneIndex = zoneIdx
                state.lookOriginX = if (z.floating) x else z.centerX
                state.lookOriginY = if (z.floating) y else z.centerY
                state.lookThumbX = x
                state.lookThumbY = y
            }
        }

        recomputeDerivedOutputs()
        state.notifyChanged()
    }

    private fun handlePointerMove(pointerId: Int, x: Float, y: Float): Boolean {
        val zoneIdx = pointerZoneIndex[pointerId]
        if (zoneIdx < 0) return false
        pointerCurX[pointerId] = x
        pointerCurY[pointerId] = y

        val z = layout.zones[zoneIdx]
        if (z.kind == ControlKind.SLIDER_Y && z.cruiseNotch) {
            val norm = verticalSliderValue(z, y)
            if (norm >= CRUISE_LOCK_THRESHOLD && !state.cruiseLocked) {
                state.cruiseLocked = true
                if (state.settings.hapticsEnabled) haptics.comboThud()
                state.triggerEdgePulse(BezelEdge.RIGHT, 1)
            } else if (norm < CRUISE_UNLOCK_THRESHOLD && state.cruiseLocked) {
                state.cruiseLocked = false
                if (state.settings.hapticsEnabled) haptics.detentTick()
            }
        }
        return true
    }

    private fun handlePointerUp(pointerId: Int) {
        val zoneIdx = pointerZoneIndex[pointerId]
        pointerActive[pointerId] = false
        pointerZoneIndex[pointerId] = -1

        if (zoneIdx == SPECIAL_HOME) {
            state.homePressed = false
            state.notifyChanged()
            state.onHomeRequested?.invoke()
            return
        }
        if (zoneIdx < 0) return

        recomputeDerivedOutputs()
        state.notifyChanged()
    }

    private fun hitTest(x: Float, y: Float): Int {
        val n = layout.hitOrderCount
        for (i in 0 until n) {
            val idx = layout.hitOrder[i]
            val z = layout.zones[idx]
            if ((z.kind == ControlKind.STICK_LEFT || z.kind == ControlKind.STICK_RIGHT) && isZoneHeld(idx)) {
                continue
            }
            if (z.contains(x, y)) return idx
        }
        return -1
    }

    private fun isZoneHeld(targetIdx: Int): Boolean {
        for (i in 0 until MAX_POINTERS) {
            if (pointerActive[i] && pointerZoneIndex[i] == targetIdx) return true
        }
        return false
    }

    private fun recomputeDerivedOutputs() {
        val cfg = state.settings
        val stickDz = cfg.stickDeadzone
        val stickExp = cfg.curveExponent
        val steerDz = (stickDz * 0.45f).coerceIn(0.02f, 0.14f)

        var mask = 0
        var lt = 0f
        var rt = if (state.cruiseLocked) 1f else 0f
        var moveFound = false
        var lookFound = false
        var steerFound = false
        var steerVal = 0f

        for (i in 0 until layout.zoneCount) {
            state.zonePressed[i] = false
            state.zoneValue[i] = 0f
            state.zoneDpadMask[i] = 0
        }

        for (p in 0 until MAX_POINTERS) {
            if (!pointerActive[p]) continue
            val idx = pointerZoneIndex[p]
            if (idx < 0 || idx >= layout.zoneCount) continue
            val z = layout.zones[idx]
            state.zonePressed[idx] = true

            when (z.kind) {
                ControlKind.BUTTON,
                ControlKind.COMBO,
                ControlKind.TOUCHPAD -> {
                    mask = mask or z.buttonMask
                    if (z.hasAnalogLt) lt = 1f
                    if (z.hasAnalogRt) rt = 1f
                }

                ControlKind.DPAD -> {
                    val dirMask = computeDpadDirection(z, pointerCurX[p], pointerCurY[p])
                    state.zoneDpadMask[idx] = state.zoneDpadMask[idx] or dirMask
                    if ((dirMask and DpadBits.UP) != 0) mask = mask or Buttons.DPAD_UP
                    if ((dirMask and DpadBits.DOWN) != 0) mask = mask or Buttons.DPAD_DOWN
                    if ((dirMask and DpadBits.LEFT) != 0) mask = mask or Buttons.DPAD_LEFT
                    if ((dirMask and DpadBits.RIGHT) != 0) mask = mask or Buttons.DPAD_RIGHT
                }

                ControlKind.SLIDER_Y -> {
                    val raw = verticalSliderValue(z, pointerCurY[p])
                    val v = InputMath.applyTriggerCurve(raw)
                    val effective = if (z.cruiseNotch && state.cruiseLocked) 1f else v
                    state.zoneValue[idx] = effective
                    if (z.hasAnalogLt) {
                        if (effective > lt) lt = effective
                    } else if (z.hasAnalogRt || !z.hasAnalogLt) {
                        if (effective > rt) rt = effective
                    }
                }

                ControlKind.STEER_BAR -> {
                    steerFound = true
                    val raw = ((pointerCurX[p] - z.centerX) / (z.width * 0.44f)).coerceIn(-1f, 1f)
                    steerVal = InputMath.applyAxisCurve(raw, steerDz, stickExp)
                    state.zoneValue[idx] = steerVal
                }

                ControlKind.STICK_LEFT -> {
                    moveFound = true
                    val ox = state.moveOriginX
                    val oy = state.moveOriginY
                    val dx = pointerCurX[p] - ox
                    val dy = pointerCurY[p] - oy
                    val r = z.stickRadius
                    val distSq = dx * dx + dy * dy
                    val clampedX: Float
                    val clampedY: Float
                    if (distSq > r * r) {
                        val inv = r / sqrt(distSq)
                        clampedX = ox + dx * inv
                        clampedY = oy + dy * inv
                    } else {
                        clampedX = pointerCurX[p]
                        clampedY = pointerCurY[p]
                    }
                    state.moveThumbX = clampedX
                    state.moveThumbY = clampedY
                    InputMath.applyRadialCurve(
                        rawX = (clampedX - ox) / r,
                        rawY = (clampedY - oy) / r,
                        deadzone = stickDz,
                        exponent = stickExp,
                        outXY = stickScratch,
                    )
                    state.moveX = stickScratch[0]
                    state.moveY = stickScratch[1]
                }

                ControlKind.STICK_RIGHT -> {
                    lookFound = true
                    val ox = state.lookOriginX
                    val oy = state.lookOriginY
                    val dx = pointerCurX[p] - ox
                    val dy = pointerCurY[p] - oy
                    val r = z.stickRadius
                    val distSq = dx * dx + dy * dy
                    val clampedX: Float
                    val clampedY: Float
                    if (distSq > r * r) {
                        val inv = r / sqrt(distSq)
                        clampedX = ox + dx * inv
                        clampedY = oy + dy * inv
                    } else {
                        clampedX = pointerCurX[p]
                        clampedY = pointerCurY[p]
                    }
                    state.lookThumbX = clampedX
                    state.lookThumbY = clampedY
                    InputMath.applyRadialCurve(
                        rawX = (clampedX - ox) / r,
                        rawY = (clampedY - oy) / r,
                        deadzone = (stickDz * 0.75f).coerceIn(0.02f, 0.25f),
                        exponent = stickExp,
                        outXY = stickScratch,
                    )
                    state.lookX = stickScratch[0]
                    state.lookY = stickScratch[1]
                }
            }
        }

        if (!moveFound) {
            state.moveActive = false
            state.moveZoneIndex = -1
            state.moveX = 0f
            state.moveY = 0f
        }
        if (!lookFound) {
            state.lookActive = false
            state.lookZoneIndex = -1
            state.lookX = 0f
            state.lookY = 0f
        }
        state.steerTouchActive = steerFound
        state.steer = when {
            steerFound -> steerVal
            state.gyroEnabled -> state.gyroSteer
            else -> 0f
        }

        // Keep cruise-lock value visibly reflected on the Gas slider even after finger lifts
        if (state.cruiseLocked) {
            for (i in 0 until layout.zoneCount) {
                if (layout.zones[i].cruiseNotch) {
                    state.zoneValue[i] = 1f
                }
            }
        }

        state.touchButtonsMask = mask
        state.lt = lt
        state.rt = rt
    }

    private fun computeDpadDirection(z: RuntimeZone, x: Float, y: Float): Int {
        val dx = (x - z.centerX) / (z.width * 0.5f).coerceAtLeast(1f)
        val dy = (y - z.centerY) / (z.height * 0.5f).coerceAtLeast(1f)
        if (dx * dx + dy * dy < 0.04f) return 0
        var bits = 0
        if (dy < -0.32f) bits = bits or DpadBits.UP
        if (dy > 0.32f) bits = bits or DpadBits.DOWN
        if (dx < -0.32f) bits = bits or DpadBits.LEFT
        if (dx > 0.32f) bits = bits or DpadBits.RIGHT
        if (bits == 0) {
            bits = if (abs(dx) > abs(dy)) {
                if (dx < 0f) DpadBits.LEFT else DpadBits.RIGHT
            } else {
                if (dy < 0f) DpadBits.UP else DpadBits.DOWN
            }
        }
        return bits
    }

    private fun verticalSliderValue(z: RuntimeZone, y: Float): Float {
        val h = z.height
        if (h <= 1f) return 0f
        return ((z.bottom - y) / h).coerceIn(0f, 1f)
    }

    private companion object {
        const val MAX_POINTERS = 16
        const val SPECIAL_HOME = -10
        const val CRUISE_LOCK_THRESHOLD = 0.87f
        const val CRUISE_UNLOCK_THRESHOLD = 0.72f
    }
}
