package com.glasspad.app.input

import android.view.MotionEvent

/**
 * Zero-allocation multi-touch dispatcher tracking up to [MAX_POINTERS] simultaneous fingers
 * using flat primitive arrays. Guarantees 5+ simultaneous touches without dropping presses.
 */
class MultiTouchDispatcher(
    private val state: ControllerState,
    private val layout: LayoutZones,
    private val haptics: HapticsEngine,
) {
    private val pointerActive = BooleanArray(MAX_POINTERS)
    private val pointerZoneId = IntArray(MAX_POINTERS) { -1 }
    private val pointerDownX = FloatArray(MAX_POINTERS)
    private val pointerDownY = FloatArray(MAX_POINTERS)
    private val pointerCurX = FloatArray(MAX_POINTERS)
    private val pointerCurY = FloatArray(MAX_POINTERS)

    // Pre-allocated scratch buffer for radial stick output.
    private val stickScratch = FloatArray(2)

    fun reset() {
        for (i in 0 until MAX_POINTERS) {
            pointerActive[i] = false
            pointerZoneId[i] = -1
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
                    val x = event.getX(idx)
                    val y = event.getY(idx)
                    handlePointerDown(id, x, y)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                val count = event.pointerCount
                var dirty = false
                for (i in 0 until count) {
                    val id = event.getPointerId(i)
                    if (id in 0 until MAX_POINTERS && pointerActive[id]) {
                        val x = event.getX(i)
                        val y = event.getY(i)
                        if (handlePointerMove(id, x, y)) {
                            dirty = true
                        }
                    }
                }
                if (dirty) {
                    recomputeDerivedOutputs()
                    state.notifyChanged()
                }
                return true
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
                return true
            }
        }
        return true
    }

    private fun handlePointerDown(pointerId: Int, x: Float, y: Float) {
        val zoneId = hitTest(x, y)
        pointerActive[pointerId] = true
        pointerZoneId[pointerId] = zoneId
        pointerDownX[pointerId] = x
        pointerDownY[pointerId] = y
        pointerCurX[pointerId] = x
        pointerCurY[pointerId] = y

        if (zoneId < 0) return

        val zone = layout.get(zoneId)
        when (zone.kind) {
            ZoneKind.PROFILE_SWITCH -> {
                val next = if (state.profile == GameProfile.QUEENS_CRIMSON) {
                    GameProfile.VINEWOOD_DUSK
                } else {
                    GameProfile.QUEENS_CRIMSON
                }
                haptics.detentTick()
                state.triggerEdgePulse(BezelEdge.TOP, 0)
                reset()
                state.profile = next
                state.onProfileChanged?.invoke(next)
                state.notifyChanged()
                return
            }

            ZoneKind.GTA_MODE_TOGGLE -> {
                val next = if (x < zone.centerX) GtaMode.ON_FOOT else GtaMode.DRIVING
                if (next != state.gtaMode) {
                    haptics.detentTick()
                    state.triggerEdgePulse(BezelEdge.TOP, 1)
                    reset()
                    state.gtaMode = next
                    state.onGtaModeChanged?.invoke(next)
                    state.notifyChanged()
                }
                return
            }

            ZoneKind.GYRO_TOGGLE -> {
                val enabled = !state.gyroEnabled
                state.gyroEnabled = enabled
                if (!enabled && !state.steerTouchActive) {
                    state.steer = 0f
                }
                haptics.detentTick()
                state.triggerEdgePulse(BezelEdge.BOTTOM, 1)
                state.onGyroToggled?.invoke(enabled)
                state.notifyChanged()
                return
            }

            ZoneKind.DIGITAL_BUTTON -> {
                haptics.buttonPress()
                state.triggerEdgePulse(zone.edge, zone.tone)
            }

            ZoneKind.COMBO_BUTTON -> {
                haptics.comboThud()
                state.triggerEdgePulse(zone.edge, zone.tone)
            }

            ZoneKind.ANALOG_SLIDER_Y -> {
                haptics.detentTick()
                state.triggerEdgePulse(zone.edge, zone.tone)
                // Pressing brake cancels active cruise-lock.
                if (zoneId == ZoneId.DRV_LT_BRAKE && state.cruiseLocked) {
                    state.cruiseLocked = false
                }
            }

            ZoneKind.GAS_CRUISE_SLIDER -> {
                val normY = verticalSliderValue(zone, y)
                if (state.cruiseLocked && normY < CRUISE_LOCK_THRESHOLD) {
                    state.cruiseLocked = false
                }
                haptics.detentTick()
                state.triggerEdgePulse(zone.edge, zone.tone)
            }

            ZoneKind.ANALOG_SLIDER_X_CENTERED -> {
                state.triggerEdgePulse(zone.edge, zone.tone)
            }

            ZoneKind.FLOATING_STICK -> {
                state.moveActive = true
                state.moveOriginX = x
                state.moveOriginY = y
                state.moveThumbX = x
                state.moveThumbY = y
                state.triggerEdgePulse(BezelEdge.LEFT, 0)
            }

            ZoneKind.LOOK_PAD -> {
                state.lookActive = true
                state.lookOriginX = x
                state.lookOriginY = y
                state.lookThumbX = x
                state.lookThumbY = y
            }

            ZoneKind.NONE -> Unit
        }

        recomputeDerivedOutputs()
        state.notifyChanged()
    }

    private fun handlePointerMove(pointerId: Int, x: Float, y: Float): Boolean {
        val zoneId = pointerZoneId[pointerId]
        if (zoneId < 0) return false
        pointerCurX[pointerId] = x
        pointerCurY[pointerId] = y

        val zone = layout.get(zoneId)
        if (zone.kind == ZoneKind.GAS_CRUISE_SLIDER) {
            val norm = verticalSliderValue(zone, y)
            if (norm >= CRUISE_LOCK_THRESHOLD && !state.cruiseLocked) {
                state.cruiseLocked = true
                haptics.comboThud()
                state.triggerEdgePulse(BezelEdge.RIGHT, 1)
            } else if (norm < CRUISE_UNLOCK_THRESHOLD && state.cruiseLocked) {
                state.cruiseLocked = false
                haptics.detentTick()
            }
        }
        return true
    }

    private fun handlePointerUp(pointerId: Int) {
        val zoneId = pointerZoneId[pointerId]
        pointerActive[pointerId] = false
        pointerZoneId[pointerId] = -1
        if (zoneId < 0) return

        recomputeDerivedOutputs()
        state.notifyChanged()
    }

    private fun hitTest(x: Float, y: Float): Int {
        val order = layout.activeHitOrder(state.profile, state.gtaMode)
        for (i in order.indices) {
            val id = order[i]
            val z = layout.get(id)
            if (z.kind == ZoneKind.NONE) continue
            // Skip duplicate stick/look claim if another finger already owns that pad.
            if (z.kind == ZoneKind.FLOATING_STICK && isZoneHeld(id)) continue
            if (z.kind == ZoneKind.LOOK_PAD && isZoneHeld(id)) continue
            if (z.contains(x, y)) return id
        }
        return -1
    }

    private fun isZoneHeld(targetId: Int): Boolean {
        for (i in 0 until MAX_POINTERS) {
            if (pointerActive[i] && pointerZoneId[i] == targetId) return true
        }
        return false
    }

    private fun recomputeDerivedOutputs() {
        var mask = 0
        var lt = 0f
        var rt = if (state.cruiseLocked) 1f else 0f
        var moveFound = false
        var lookFound = false
        var steerFound = false
        var steerVal = 0f

        for (i in state.zonePressed.indices) {
            state.zonePressed[i] = false
            state.zoneValue[i] = 0f
        }

        for (p in 0 until MAX_POINTERS) {
            if (!pointerActive[p]) continue
            val id = pointerZoneId[p]
            if (id < 0) continue
            val z = layout.get(id)
            state.zonePressed[id] = true

            when (z.kind) {
                ZoneKind.DIGITAL_BUTTON,
                ZoneKind.COMBO_BUTTON -> {
                    mask = mask or z.buttonMask
                }

                ZoneKind.ANALOG_SLIDER_Y -> {
                    val v = InputMath.applyTriggerCurve(verticalSliderValue(z, pointerCurY[p]))
                    state.zoneValue[id] = v
                    if (id == ZoneId.SM_LT_AIM || id == ZoneId.GTA_LT_AIM || id == ZoneId.DRV_LT_BRAKE) {
                        if (v > lt) lt = v
                    } else {
                        if (v > rt) rt = v
                    }
                }

                ZoneKind.GAS_CRUISE_SLIDER -> {
                    val v = InputMath.applyTriggerCurve(verticalSliderValue(z, pointerCurY[p]))
                    state.zoneValue[id] = if (state.cruiseLocked) 1f else v
                    val effective = if (state.cruiseLocked) 1f else v
                    if (effective > rt) rt = effective
                }

                ZoneKind.ANALOG_SLIDER_X_CENTERED -> {
                    steerFound = true
                    val raw = ((pointerCurX[p] - z.centerX) / (z.width * 0.44f)).coerceIn(-1f, 1f)
                    steerVal = InputMath.applyAxisCurve(
                        raw = raw,
                        deadzone = InputMath.DEFAULT_STEER_DEADZONE,
                        exponent = InputMath.DEFAULT_STEER_EXPONENT,
                    )
                    state.zoneValue[id] = steerVal
                }

                ZoneKind.FLOATING_STICK -> {
                    moveFound = true
                    val ox = state.moveOriginX
                    val oy = state.moveOriginY
                    val dx = pointerCurX[p] - ox
                    val dy = pointerCurY[p] - oy
                    val r = layout.stickRadius
                    val distSq = dx * dx + dy * dy
                    val clampedX: Float
                    val clampedY: Float
                    if (distSq > r * r) {
                        val inv = r / kotlin.math.sqrt(distSq)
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
                        deadzone = InputMath.DEFAULT_STICK_DEADZONE,
                        exponent = InputMath.DEFAULT_STICK_EXPONENT,
                        outXY = stickScratch,
                    )
                    state.moveX = stickScratch[0]
                    state.moveY = stickScratch[1]
                }

                ZoneKind.LOOK_PAD -> {
                    lookFound = true
                    val ox = state.lookOriginX
                    val oy = state.lookOriginY
                    val dx = pointerCurX[p] - ox
                    val dy = pointerCurY[p] - oy
                    val r = layout.lookRadius
                    val distSq = dx * dx + dy * dy
                    val clampedX: Float
                    val clampedY: Float
                    if (distSq > r * r) {
                        val inv = r / kotlin.math.sqrt(distSq)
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
                        deadzone = 0.08f,
                        exponent = 1.55f,
                        outXY = stickScratch,
                    )
                    state.lookX = stickScratch[0]
                    state.lookY = stickScratch[1]
                }

                else -> Unit
            }
        }

        if (!moveFound) {
            state.moveActive = false
            state.moveX = 0f
            state.moveY = 0f
        }
        if (!lookFound) {
            state.lookActive = false
            state.lookX = 0f
            state.lookY = 0f
        }
        state.steerTouchActive = steerFound
        state.steer = when {
            steerFound -> steerVal
            state.gyroEnabled -> state.gyroSteer
            else -> 0f
        }
        if (state.cruiseLocked) {
            state.zoneValue[ZoneId.DRV_RT_GAS] = 1f
        }

        state.touchButtonsMask = mask
        state.lt = lt
        state.rt = rt
    }

    private fun verticalSliderValue(zone: TouchZone, y: Float): Float {
        val h = zone.height
        if (h <= 1f) return 0f
        return ((zone.bottom - y) / h).coerceIn(0f, 1f)
    }

    private companion object {
        const val MAX_POINTERS = 16
        const val CRUISE_LOCK_THRESHOLD = 0.87f
        const val CRUISE_UNLOCK_THRESHOLD = 0.72f
    }
}
