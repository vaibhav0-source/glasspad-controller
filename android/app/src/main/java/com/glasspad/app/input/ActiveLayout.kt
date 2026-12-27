package com.glasspad.app.input

import com.glasspad.app.data.ControlKind
import com.glasspad.app.data.ControlSpec
import com.glasspad.app.data.ControlStyle
import com.glasspad.app.data.LayoutProfile
import com.glasspad.app.ui.GlassIcon
import kotlin.math.min

/**
 * Pre-allocated runtime rectangle + binding record computed once on layout/resize/mode change.
 * Shared as the single source of truth between rendering and zero-allocation hit-testing.
 */
class RuntimeZone {
    var active: Boolean = false
    var specId: String = ""
    var kind: ControlKind = ControlKind.BUTTON
    var style: ControlStyle = ControlStyle.KEYCAP
    var buttonMask: Int = 0
    var hasAnalogLt: Boolean = false
    var hasAnalogRt: Boolean = false
    var edge: Int = BezelEdge.RIGHT
    var tone: Int = 0
    var left: Float = 0f
    var top: Float = 0f
    var right: Float = 0f
    var bottom: Float = 0f
    var hitSlop: Float = 0f
    var label: String = ""
    var subLabel: String = ""
    var badge: String = ""
    var icon: GlassIcon? = null
    var floating: Boolean = false
    var cruiseNotch: Boolean = false
    var compact: Boolean = false
    var inTopBar: Boolean = false
    var modeGroup: Int = 0
    var showSpawnArea: Boolean = false
    var stickRadius: Float = 56f

    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun contains(x: Float, y: Float): Boolean {
        return x >= left - hitSlop && x <= right + hitSlop && y >= top - hitSlop && y <= bottom + hitSlop
    }
}

class ActiveLayout {
    val zones: Array<RuntimeZone> = Array(ControllerState.MAX_ZONES) { RuntimeZone() }
    var zoneCount: Int = 0
        private set

    // Pre-allocated hit-test order (top pills & buttons before floating stick/look spawn areas)
    val hitOrder: IntArray = IntArray(ControllerState.MAX_ZONES)
    var hitOrderCount: Int = 0
        private set

    // Built-in chrome rects
    var homeLeft = 0f; var homeTop = 0f; var homeRight = 0f; var homeBottom = 0f
    var modeLeft = 0f; var modeTop = 0f; var modeRight = 0f; var modeBottom = 0f
    var demoLeft = 0f; var demoTop = 0f; var demoRight = 0f; var demoBottom = 0f
    var gyroLeft = 0f; var gyroTop = 0f; var gyroRight = 0f; var gyroBottom = 0f
    var gyroVisible = false
    var steerZoneIndex = -1

    var width: Float = 0f
        private set
    var height: Float = 0f
        private set
    var density: Float = 1f
        private set
    var safeLeft = 0f; var safeTop = 0f; var safeRight = 0f; var safeBottom = 0f
    var contentTop = 0f; var contentBottom = 0f
    var topBarTop = 0f; var topBarHeight = 0f

    var currentProfile: LayoutProfile? = null
        private set

    fun containsHome(x: Float, y: Float): Boolean =
        x >= homeLeft - 6f * density && x <= homeRight + 6f * density && y >= homeTop - 6f * density && y <= homeBottom + 6f * density

    fun containsModeToggle(x: Float, y: Float): Boolean =
        currentProfile?.hasSubModes == true &&
            x >= modeLeft - 4f * density && x <= modeRight + 4f * density && y >= modeTop - 4f * density && y <= modeBottom + 4f * density

    fun containsGyroToggle(x: Float, y: Float): Boolean =
        gyroVisible &&
            x >= gyroLeft - 8f * density && x <= gyroRight + 8f * density && y >= gyroTop - 8f * density && y <= gyroBottom + 8f * density

    fun compute(
        profile: LayoutProfile,
        viewWidth: Float,
        viewHeight: Float,
        density: Float,
        insetLeft: Float = 0f,
        insetTop: Float = 0f,
        insetRight: Float = 0f,
        insetBottom: Float = 0f,
    ) {
        currentProfile = profile
        if (viewWidth <= 0f || viewHeight <= 0f) return
        width = viewWidth
        height = viewHeight
        this.density = density

        val dp = density
        safeLeft = insetLeft + 12f * dp
        safeRight = viewWidth - insetRight - 12f * dp
        safeTop = insetTop + 8f * dp
        safeBottom = viewHeight - insetBottom - 10f * dp
        val safeW = (safeRight - safeLeft).coerceAtLeast(320f * dp)
        val safeH = (safeBottom - safeTop).coerceAtLeast(220f * dp)

        topBarTop = safeTop
        topBarHeight = (safeH * 0.10f).coerceIn(28f * dp, 36f * dp)
        contentTop = topBarTop + topBarHeight + 8f * dp
        contentBottom = safeBottom
        val contentH = (contentBottom - contentTop).coerceAtLeast(180f * dp)

        // Chrome pills
        val homeW = (safeW * 0.095f).coerceIn(66f * dp, 84f * dp)
        homeLeft = safeLeft
        homeTop = topBarTop
        homeRight = safeLeft + homeW
        homeBottom = topBarTop + topBarHeight

        val demoW = (safeW * 0.088f).coerceIn(58f * dp, 76f * dp)
        demoLeft = safeRight - demoW
        demoTop = topBarTop
        demoRight = safeRight
        demoBottom = topBarTop + topBarHeight

        val modeW = (safeW * 0.21f).coerceIn(146f * dp, 184f * dp)
        val modeCenter = if (profile.hasSubModes) safeLeft + safeW * 0.43f else (safeLeft + safeRight) * 0.5f
        modeLeft = modeCenter - modeW * 0.5f
        modeTop = topBarTop
        modeRight = modeCenter + modeW * 0.5f
        modeBottom = topBarTop + topBarHeight

        // Clear zones
        val count = min(profile.controls.size, ControllerState.MAX_ZONES)
        zoneCount = count
        steerZoneIndex = -1
        gyroVisible = false

        for (i in 0 until count) {
            val spec = profile.controls[i]
            val z = zones[i]
            fillZone(z, spec, safeW, contentH, dp)
            if (spec.kind == ControlKind.STEER_BAR) {
                steerZoneIndex = i
            }
        }
        for (i in count until ControllerState.MAX_ZONES) {
            zones[i].active = false
        }

        rebuildHitOrder(GtaMode.ON_FOOT)
    }

    private fun fillZone(
        z: RuntimeZone,
        spec: ControlSpec,
        safeW: Float,
        contentH: Float,
        dp: Float,
    ) {
        z.active = true
        z.specId = spec.id
        z.kind = spec.kind
        z.style = spec.style
        z.buttonMask = spec.buttonMask
        z.hasAnalogLt = spec.bindings.any { it == com.glasspad.app.data.InputFunction.LT_L2 }
        z.hasAnalogRt = spec.bindings.any { it == com.glasspad.app.data.InputFunction.RT_R2 }
        z.edge = spec.edge
        z.tone = spec.tone
        z.label = spec.label
        z.subLabel = spec.subLabel
        z.badge = spec.badge
        z.icon = spec.icon
        z.floating = spec.floating
        z.cruiseNotch = spec.cruiseNotch
        z.compact = spec.compact
        z.inTopBar = spec.inTopBar
        z.modeGroup = spec.modeGroup
        z.showSpawnArea = spec.showSpawnArea

        val cx = safeLeft + spec.x * safeW
        val w = (spec.w * safeW).coerceAtLeast(36f * dp)

        if (spec.inTopBar) {
            val h = topBarHeight * spec.h.coerceIn(0.75f, 1.0f)
            val cy = topBarTop + topBarHeight * 0.5f
            z.left = cx - w * 0.5f
            z.top = cy - h * 0.5f
            z.right = cx + w * 0.5f
            z.bottom = cy + h * 0.5f
            z.hitSlop = 3f * dp
            z.stickRadius = 48f * dp
        } else {
            val h = (spec.h * contentH).coerceAtLeast(32f * dp)
            val cy = contentTop + spec.y * contentH
            z.left = cx - w * 0.5f
            z.top = cy - h * 0.5f
            z.right = cx + w * 0.5f
            z.bottom = cy + h * 0.5f
            z.hitSlop = when (spec.kind) {
                ControlKind.STICK_LEFT, ControlKind.STICK_RIGHT -> 0f
                ControlKind.DPAD -> 6f * dp
                else -> 4f * dp
            }
            z.stickRadius = if (spec.floating) {
                min(safeW * 0.082f, contentH * 0.245f).coerceIn(44f * dp, 68f * dp)
            } else {
                (min(w, h) * 0.43f).coerceIn(38f * dp, 68f * dp)
            }
        }
    }

    fun rebuildHitOrder(gtaMode: GtaMode) {
        val hasSub = currentProfile?.hasSubModes == true
        var n = 0
        gyroVisible = false

        // Pass 1: top bar pills
        for (i in 0 until zoneCount) {
            val z = zones[i]
            if (!isVisibleInMode(z, hasSub, gtaMode)) continue
            if (z.inTopBar) hitOrder[n++] = i
        }
        // Pass 2: buttons, combos, dpad, touchpad, sliders, steer bar
        for (i in 0 until zoneCount) {
            val z = zones[i]
            if (!isVisibleInMode(z, hasSub, gtaMode)) continue
            if (!z.inTopBar && z.kind != ControlKind.STICK_LEFT && z.kind != ControlKind.STICK_RIGHT) {
                hitOrder[n++] = i
            }
            if (z.kind == ControlKind.STEER_BAR) {
                gyroVisible = true
                val gw = (z.width * 0.24f).coerceIn(72f * density, 94f * density)
                val gh = (z.height * 0.27f).coerceIn(26f * density, 32f * density)
                gyroRight = z.right - 8f * density
                gyroLeft = gyroRight - gw
                gyroTop = z.top + 8f * density
                gyroBottom = gyroTop + gh
            }
        }
        // Pass 3: fixed sticks
        for (i in 0 until zoneCount) {
            val z = zones[i]
            if (!isVisibleInMode(z, hasSub, gtaMode)) continue
            if ((z.kind == ControlKind.STICK_LEFT || z.kind == ControlKind.STICK_RIGHT) && !z.floating) {
                hitOrder[n++] = i
            }
        }
        // Pass 4: floating stick / look spawn areas (lowest priority so buttons always win)
        for (i in 0 until zoneCount) {
            val z = zones[i]
            if (!isVisibleInMode(z, hasSub, gtaMode)) continue
            if ((z.kind == ControlKind.STICK_LEFT || z.kind == ControlKind.STICK_RIGHT) && z.floating) {
                hitOrder[n++] = i
            }
        }
        hitOrderCount = n
    }

    fun isVisibleInMode(z: RuntimeZone, hasSubModes: Boolean, gtaMode: GtaMode): Boolean {
        if (!z.active) return false
        if (!hasSubModes || z.modeGroup == 0) return true
        return if (gtaMode == GtaMode.DRIVING) z.modeGroup == 2 else z.modeGroup == 1
    }
}
