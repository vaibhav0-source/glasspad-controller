package com.glasspad.app.input

import kotlin.math.min

enum class ZoneKind {
    NONE,
    DIGITAL_BUTTON,
    COMBO_BUTTON,
    ANALOG_SLIDER_Y,
    ANALOG_SLIDER_X_CENTERED,
    GAS_CRUISE_SLIDER,
    FLOATING_STICK,
    LOOK_PAD,
    PROFILE_SWITCH,
    GTA_MODE_TOGGLE,
    GYRO_TOGGLE,
}

/**
 * Mutable, pre-allocated zone rectangle + binding metadata shared by hit-testing and Canvas rendering.
 */
class TouchZone(
    val id: Int,
    var kind: ZoneKind = ZoneKind.NONE,
    var buttonMask: Int = 0,
    var edge: Int = BezelEdge.LEFT,
    var tone: Int = 0, // 0 = primary accent, 1 = secondary accent, 2 = neutral
    var left: Float = 0f,
    var top: Float = 0f,
    var right: Float = 0f,
    var bottom: Float = 0f,
    var hitSlop: Float = 0f,
    var label: String = "",
    var subLabel: String = "",
    var badge: String = "", // Tiny 25%-opacity TV prompt corner badge (ONLY A/B/X/Y)
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun setBounds(l: Float, t: Float, r: Float, b: Float) {
        left = l
        top = t
        right = r
        bottom = b
    }

    fun contains(x: Float, y: Float): Boolean {
        return x >= left - hitSlop && x <= right + hitSlop && y >= top - hitSlop && y <= bottom + hitSlop
    }
}

/**
 * Single source of truth for controller geometry across all screen aspect ratios.
 * Updates a pre-allocated pool of [TouchZone] objects with zero per-touch allocations.
 */
class LayoutZones {
    val zones: Array<TouchZone> = Array(ZoneId.COUNT) { TouchZone(it) }

    // Active hit-test order (highest priority first so pills beat floating spawn pads).
    private val queensHitOrder = intArrayOf(
        ZoneId.PROFILE_SWITCH,
        ZoneId.SM_TOP_SCAN,
        ZoneId.SM_TOP_HEAL,
        ZoneId.SM_TOP_CAM,
        ZoneId.SM_TOP_MAP,
        ZoneId.SM_TOP_PAUSE,
        ZoneId.SM_RB_GADGET,
        ZoneId.SM_COMBO_FINISHER,
        ZoneId.SM_COMBO_YANK,
        ZoneId.SM_COMBO_SUIT,
        ZoneId.SM_X_ATTACK,
        ZoneId.SM_A_JUMP,
        ZoneId.SM_B_DODGE,
        ZoneId.SM_Y_STRIKE,
        ZoneId.SM_L3,
        ZoneId.SM_LT_AIM,
        ZoneId.SM_RT_SWING,
        ZoneId.SM_MOVE_PAD,
    )

    private val gtaFootHitOrder = intArrayOf(
        ZoneId.PROFILE_SWITCH,
        ZoneId.GTA_MODE_TOGGLE,
        ZoneId.GTA_LB_WEAPON,
        ZoneId.GTA_COMBO_SPECIAL,
        ZoneId.GTA_RB_COVER,
        ZoneId.GTA_Y_ENTER,
        ZoneId.GTA_X_JUMP,
        ZoneId.GTA_B_RELOAD,
        ZoneId.GTA_A_SPRINT,
        ZoneId.GTA_LT_AIM,
        ZoneId.GTA_MOVE_PAD,
        ZoneId.GTA_LOOK_PAD,
    )

    private val gtaDriveHitOrder = intArrayOf(
        ZoneId.PROFILE_SWITCH,
        ZoneId.GTA_MODE_TOGGLE,
        ZoneId.DRV_GYRO_TOGGLE,
        ZoneId.DRV_L3_HORN,
        ZoneId.DRV_Y_EXIT,
        ZoneId.DRV_COMBO_DRIVEBY,
        ZoneId.DRV_RB_HANDBRAKE,
        ZoneId.DRV_LT_BRAKE,
        ZoneId.DRV_RT_GAS,
        ZoneId.DRV_STEER_BAR,
    )

    var width: Float = 0f
        private set
    var height: Float = 0f
        private set
    var density: Float = 1f
        private set
    var demoPillLeft: Float = 0f
        private set
    var demoPillTop: Float = 0f
        private set
    var demoPillRight: Float = 0f
        private set
    var demoPillBottom: Float = 0f
        private set
    var stickRadius: Float = 72f
        private set
    var lookRadius: Float = 66f
        private set

    fun activeHitOrder(profile: GameProfile, gtaMode: GtaMode): IntArray {
        return when (profile) {
            GameProfile.QUEENS_CRIMSON -> queensHitOrder
            GameProfile.VINEWOOD_DUSK -> if (gtaMode == GtaMode.DRIVING) gtaDriveHitOrder else gtaFootHitOrder
        }
    }

    fun get(id: Int): TouchZone = zones[id]

    fun compute(
        viewWidth: Float,
        viewHeight: Float,
        density: Float,
        insetLeft: Float = 0f,
        insetTop: Float = 0f,
        insetRight: Float = 0f,
        insetBottom: Float = 0f,
    ) {
        if (viewWidth <= 0f || viewHeight <= 0f) return
        width = viewWidth
        height = viewHeight
        this.density = density

        val dp = density
        val safeL = insetLeft + 12f * dp
        val safeR = viewWidth - insetRight - 12f * dp
        val safeT = insetTop + 8f * dp
        val safeB = viewHeight - insetBottom - 10f * dp
        val safeW = (safeR - safeL).coerceAtLeast(320f * dp)
        val safeH = (safeB - safeT).coerceAtLeast(220f * dp)

        val topH = (safeH * 0.105f).coerceIn(30f * dp, 38f * dp)
        val topY = safeT
        val contentTop = topY + topH + 10f * dp
        val contentH = (safeB - contentTop).coerceAtLeast(180f * dp)

        stickRadius = (min(safeW * 0.088f, contentH * 0.255f)).coerceIn(48f * dp, 74f * dp)
        lookRadius = (min(safeW * 0.082f, contentH * 0.235f)).coerceIn(44f * dp, 66f * dp)

        val gap = 8f * dp
        val slop = 5f * dp

        // 1. Shared top pills
        val switchW = (safeW * 0.175f).coerceIn(112f * dp, 146f * dp)
        zones[ZoneId.PROFILE_SWITCH].apply {
            kind = ZoneKind.PROFILE_SWITCH
            edge = BezelEdge.TOP
            tone = 0
            hitSlop = 4f * dp
            setBounds(safeL, topY, safeL + switchW, topY + topH)
        }

        val demoW = (safeW * 0.09f).coerceIn(60f * dp, 78f * dp)
        demoPillLeft = safeR - demoW
        demoPillTop = topY
        demoPillRight = safeR
        demoPillBottom = topY + topH

        val centerL = safeL + switchW + 10f * dp
        val centerR = demoPillLeft - 10f * dp
        val centerW = (centerR - centerL).coerceAtLeast(140f * dp)

        val modeToggleW = (centerW * 0.44f).coerceIn(148f * dp, 196f * dp)
        val modeToggleL = (centerL + centerR - modeToggleW) * 0.5f
        zones[ZoneId.GTA_MODE_TOGGLE].apply {
            kind = ZoneKind.GTA_MODE_TOGGLE
            edge = BezelEdge.TOP
            tone = 1
            hitSlop = 4f * dp
            setBounds(modeToggleL, topY, modeToggleL + modeToggleW, topY + topH)
        }

        // 2. Queens Crimson (Spider-Man Remastered)
        computeQueensCrimson(safeL, safeR, safeB, safeW, topY, topH, contentTop, contentH, centerL, centerW, dp, gap, slop)

        // 3. Vinewood Dusk: On Foot
        computeGtaOnFoot(safeL, safeR, safeB, safeW, contentTop, contentH, dp, gap, slop)

        // 4. Vinewood Dusk: Driving
        computeGtaDriving(safeL, safeR, safeB, safeW, contentTop, contentH, dp, gap, slop)
    }

    private fun computeQueensCrimson(
        safeL: Float,
        safeR: Float,
        safeB: Float,
        safeW: Float,
        topY: Float,
        topH: Float,
        contentTop: Float,
        contentH: Float,
        centerL: Float,
        centerW: Float,
        dp: Float,
        gap: Float,
        slop: Float,
    ) {
        // Top utility strip: Scan (R3), Heal (Down), Camera (Up), Map, Pause
        val stripGap = 5f * dp
        val stripTotalW = (centerW * 0.94f).coerceAtMost(350f * dp)
        val stripStartX = centerL + (centerW - stripTotalW) * 0.5f
        val pillW = (stripTotalW - stripGap * 4f) / 5f

        configureTopButton(ZoneId.SM_TOP_SCAN, Buttons.R3, "SCAN", stripStartX + 0 * (pillW + stripGap), topY, pillW, topH, 1, dp)
        configureTopButton(ZoneId.SM_TOP_HEAL, Buttons.DPAD_DOWN, "HEAL", stripStartX + 1 * (pillW + stripGap), topY, pillW, topH, 1, dp)
        configureTopButton(ZoneId.SM_TOP_CAM, Buttons.DPAD_UP, "CAM", stripStartX + 2 * (pillW + stripGap), topY, pillW, topH, 2, dp)
        configureTopButton(ZoneId.SM_TOP_MAP, Buttons.MAP, "MAP", stripStartX + 3 * (pillW + stripGap), topY, pillW, topH, 2, dp)
        configureTopButton(ZoneId.SM_TOP_PAUSE, Buttons.PAUSE, "PAUSE", stripStartX + 4 * (pillW + stripGap), topY, pillW, topH, 2, dp)

        // Left edge: Aim (LT) analog bar
        val ltW = (safeW * 0.072f).coerceIn(48f * dp, 62f * dp)
        zones[ZoneId.SM_LT_AIM].apply {
            kind = ZoneKind.ANALOG_SLIDER_Y
            buttonMask = 0
            edge = BezelEdge.LEFT
            tone = 1
            hitSlop = slop
            label = "AIM"
            subLabel = "LT"
            badge = ""
            setBounds(safeL, contentTop + 4f * dp, safeL + ltW, safeB - 4f * dp)
        }

        // Right edge: Shoot / Gadget Wheel (RB) above tall Swing / Sprint (RT) slider
        val rtW = (safeW * 0.082f).coerceIn(54f * dp, 70f * dp)
        val rbW = (rtW * 1.48f).coerceIn(80f * dp, 102f * dp)
        val rbH = (contentH * 0.145f).coerceIn(36f * dp, 44f * dp)
        zones[ZoneId.SM_RB_GADGET].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.RB
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = slop
            label = "GADGET"
            subLabel = "RB"
            badge = ""
            setBounds(safeR - rbW, contentTop + 4f * dp, safeR, contentTop + 4f * dp + rbH)
        }
        zones[ZoneId.SM_RT_SWING].apply {
            kind = ZoneKind.ANALOG_SLIDER_Y
            buttonMask = 0
            edge = BezelEdge.RIGHT
            tone = 0
            hitSlop = slop
            label = "SWING"
            subLabel = "RT"
            badge = ""
            setBounds(safeR - rtW, zones[ZoneId.SM_RB_GADGET].bottom + gap, safeR, safeB - 4f * dp)
        }

        // Left floating thumbstick pad
        val moveLeft = zones[ZoneId.SM_LT_AIM].right + gap
        val moveRight = safeL + safeW * 0.47f
        zones[ZoneId.SM_MOVE_PAD].apply {
            kind = ZoneKind.FLOATING_STICK
            buttonMask = 0
            edge = BezelEdge.LEFT
            tone = 0
            hitSlop = 0f
            label = "MOVE"
            subLabel = ""
            badge = ""
            setBounds(moveLeft, contentTop, moveRight, safeB)
        }

        // Perch / Dive (L3) pill in lower inner-left corner
        val l3W = (safeW * 0.132f).coerceIn(88f * dp, 114f * dp)
        val l3H = (contentH * 0.14f).coerceIn(34f * dp, 44f * dp)
        zones[ZoneId.SM_L3].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.L3
            edge = BezelEdge.BOTTOM
            tone = 1
            hitSlop = slop
            label = "PERCH"
            subLabel = "L3"
            badge = ""
            setBounds(moveRight - l3W - 6f * dp, safeB - l3H - 4f * dp, moveRight - 6f * dp, safeB - 4f * dp)
        }

        // Combo pills row above right thumb arc
        val arcZoneL = safeL + safeW * 0.505f
        val comboRight = zones[ZoneId.SM_RB_GADGET].left - gap
        val comboGap = 6f * dp
        val comboH = rbH
        val comboY = contentTop + 4f * dp
        val comboW = ((comboRight - arcZoneL - comboGap * 2f) / 3f).coerceAtLeast(52f * dp)

        zones[ZoneId.SM_COMBO_FINISHER].apply {
            kind = ZoneKind.COMBO_BUTTON
            buttonMask = Buttons.A or Buttons.B
            edge = BezelEdge.RIGHT
            tone = 0
            hitSlop = 3f * dp
            label = "FINISH"
            subLabel = "A+B"
            badge = ""
            setBounds(arcZoneL, comboY, arcZoneL + comboW, comboY + comboH)
        }
        zones[ZoneId.SM_COMBO_YANK].apply {
            kind = ZoneKind.COMBO_BUTTON
            buttonMask = Buttons.LB or Buttons.RB
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = 3f * dp
            label = "YANK"
            subLabel = "LB+RB"
            badge = ""
            setBounds(arcZoneL + comboW + comboGap, comboY, arcZoneL + comboW * 2f + comboGap, comboY + comboH)
        }
        zones[ZoneId.SM_COMBO_SUIT].apply {
            kind = ZoneKind.COMBO_BUTTON
            buttonMask = Buttons.L3 or Buttons.R3
            edge = BezelEdge.RIGHT
            tone = 0
            hitSlop = 3f * dp
            label = "SUIT"
            subLabel = "L3+R3"
            badge = ""
            setBounds(arcZoneL + (comboW + comboGap) * 2f, comboY, comboRight, comboY + comboH)
        }

        // Right thumb arc: Large Attack (X), Jump/Web Zip (A), Dodge (B), Web Strike (Y)
        val arcL = safeL + safeW * 0.50f
        val arcR = zones[ZoneId.SM_RT_SWING].left - 10f * dp
        val arcT = comboY + comboH + 10f * dp
        val arcB = safeB - 4f * dp
        val arcW = (arcR - arcL).coerceAtLeast(160f * dp)
        val arcH = (arcB - arcT).coerceAtLeast(150f * dp)

        val btnSmall = min(arcW * 0.275f, arcH * 0.345f).coerceIn(52f * dp, 72f * dp)
        val btnLarge = (btnSmall * 1.24f).coerceIn(66f * dp, 90f * dp)
        val halfS = btnSmall * 0.5f
        val halfL = btnLarge * 0.5f

        val yCx = arcL + arcW * 0.55f
        val yCy = arcT + halfS + 4f * dp
        val xCx = arcL + arcW * 0.26f
        val xCy = arcT + arcH * 0.52f
        val bCx = arcR - halfS - 2f * dp
        val bCy = arcT + arcH * 0.44f
        val aCx = arcL + arcW * 0.57f
        val aCy = arcB - halfS - 4f * dp

        zones[ZoneId.SM_X_ATTACK].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.X
            edge = BezelEdge.RIGHT
            tone = 0
            hitSlop = slop
            label = "ATTACK"
            subLabel = ""
            badge = "X"
            setBounds(xCx - halfL, xCy - halfL, xCx + halfL, xCy + halfL)
        }
        zones[ZoneId.SM_Y_STRIKE].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.Y
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = slop
            label = "STRIKE"
            subLabel = ""
            badge = "Y"
            setBounds(yCx - halfS, yCy - halfS, yCx + halfS, yCy + halfS)
        }
        zones[ZoneId.SM_B_DODGE].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.B
            edge = BezelEdge.RIGHT
            tone = 0
            hitSlop = slop
            label = "DODGE"
            subLabel = ""
            badge = "B"
            setBounds(bCx - halfS, bCy - halfS, bCx + halfS, bCy + halfS)
        }
        zones[ZoneId.SM_A_JUMP].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.A
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = slop
            label = "ZIP"
            subLabel = ""
            badge = "A"
            setBounds(aCx - halfS, aCy - halfS, aCx + halfS, aCy + halfS)
        }
    }

    private fun computeGtaOnFoot(
        safeL: Float,
        safeR: Float,
        safeB: Float,
        safeW: Float,
        contentTop: Float,
        contentH: Float,
        dp: Float,
        gap: Float,
        slop: Float,
    ) {
        val leftColW = (safeW * 0.088f).coerceIn(58f * dp, 76f * dp)
        val topBtnH = (contentH * 0.145f).coerceIn(36f * dp, 44f * dp)

        // Left edge: Weapon Wheel (LB) hold above Aim (LT) bar
        zones[ZoneId.GTA_LB_WEAPON].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.LB
            edge = BezelEdge.LEFT
            tone = 0
            hitSlop = slop
            label = "WHEEL"
            subLabel = "LB"
            badge = ""
            setBounds(safeL, contentTop + 4f * dp, safeL + leftColW * 1.25f, contentTop + 4f * dp + topBtnH)
        }
        zones[ZoneId.GTA_LT_AIM].apply {
            kind = ZoneKind.ANALOG_SLIDER_Y
            buttonMask = 0
            edge = BezelEdge.LEFT
            tone = 0
            hitSlop = slop
            label = "AIM"
            subLabel = "LT"
            badge = ""
            setBounds(safeL, zones[ZoneId.GTA_LB_WEAPON].bottom + gap, safeL + leftColW, safeB - 4f * dp)
        }

        // Left floating Move stick
        val moveLeft = zones[ZoneId.GTA_LT_AIM].right + gap
        val moveRight = safeL + safeW * 0.44f
        zones[ZoneId.GTA_MOVE_PAD].apply {
            kind = ZoneKind.FLOATING_STICK
            buttonMask = 0
            edge = BezelEdge.LEFT
            tone = 0
            hitSlop = 0f
            label = "MOVE"
            subLabel = ""
            badge = ""
            setBounds(moveLeft, contentTop, moveRight, safeB)
        }

        // Right Look trackpad covers open right side behind the action arc
        val lookLeft = moveRight + 10f * dp
        zones[ZoneId.GTA_LOOK_PAD].apply {
            kind = ZoneKind.LOOK_PAD
            buttonMask = 0
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = 0f
            label = "LOOK"
            subLabel = ""
            badge = ""
            setBounds(lookLeft, contentTop, safeR, safeB)
        }

        // Top right pills: Special (L3+R3) + Cover (RB)
        val specialW = (safeW * 0.145f).coerceIn(96f * dp, 128f * dp)
        val coverW = (safeW * 0.115f).coerceIn(76f * dp, 102f * dp)
        zones[ZoneId.GTA_RB_COVER].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.RB
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = slop
            label = "COVER"
            subLabel = "RB"
            badge = ""
            setBounds(safeR - coverW, contentTop + 4f * dp, safeR, contentTop + 4f * dp + topBtnH)
        }
        zones[ZoneId.GTA_COMBO_SPECIAL].apply {
            kind = ZoneKind.COMBO_BUTTON
            buttonMask = Buttons.L3 or Buttons.R3
            edge = BezelEdge.RIGHT
            tone = 0
            hitSlop = 3f * dp
            label = "SPECIAL"
            subLabel = "L3+R3"
            badge = ""
            setBounds(
                zones[ZoneId.GTA_RB_COVER].left - gap - specialW,
                contentTop + 4f * dp,
                zones[ZoneId.GTA_RB_COVER].left - gap,
                contentTop + 4f * dp + topBtnH,
            )
        }

        // Compact right action cluster: Enter Car (Y), Jump (X), Reload (B), Sprint (A)
        val clusterR = safeR - 4f * dp
        val clusterL = safeL + safeW * 0.61f
        val clusterT = contentTop + topBtnH + 14f * dp
        val clusterB = safeB - 4f * dp
        val clusterW = (clusterR - clusterL).coerceAtLeast(155f * dp)
        val clusterH = (clusterB - clusterT).coerceAtLeast(145f * dp)

        val btn = min(clusterW * 0.285f, clusterH * 0.34f).coerceIn(50f * dp, 66f * dp)
        val btnSprint = (btn * 1.15f).coerceIn(58f * dp, 76f * dp)
        val half = btn * 0.5f
        val halfSp = btnSprint * 0.5f

        val yCx = clusterL + clusterW * 0.62f
        val yCy = clusterT + half + 4f * dp
        val xCx = clusterL + clusterW * 0.30f
        val xCy = clusterT + clusterH * 0.50f
        val bCx = clusterR - half
        val bCy = clusterT + clusterH * 0.45f
        val aCx = clusterL + clusterW * 0.61f
        val aCy = clusterB - halfSp - 2f * dp

        zones[ZoneId.GTA_Y_ENTER].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.Y
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = slop
            label = "CAR"
            subLabel = ""
            badge = "Y"
            setBounds(yCx - half, yCy - half, yCx + half, yCy + half)
        }
        zones[ZoneId.GTA_X_JUMP].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.X
            edge = BezelEdge.RIGHT
            tone = 0
            hitSlop = slop
            label = "JUMP"
            subLabel = ""
            badge = "X"
            setBounds(xCx - half, xCy - half, xCx + half, xCy + half)
        }
        zones[ZoneId.GTA_B_RELOAD].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.B
            edge = BezelEdge.RIGHT
            tone = 0
            hitSlop = slop
            label = "RELOAD"
            subLabel = ""
            badge = "B"
            setBounds(bCx - half, bCy - half, bCx + half, bCy + half)
        }
        zones[ZoneId.GTA_A_SPRINT].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.A
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = slop
            label = "SPRINT"
            subLabel = ""
            badge = "A"
            setBounds(aCx - halfSp, aCy - halfSp, aCx + halfSp, aCy + halfSp)
        }
    }

    private fun computeGtaDriving(
        safeL: Float,
        safeR: Float,
        safeB: Float,
        safeW: Float,
        contentTop: Float,
        contentH: Float,
        dp: Float,
        gap: Float,
        slop: Float,
    ) {
        val pedalW = (safeW * 0.135f).coerceIn(82f * dp, 114f * dp)
        val topBtnH = (contentH * 0.155f).coerceIn(36f * dp, 46f * dp)

        // Left: Horn (L3) above tall Brake (LT) pedal
        zones[ZoneId.DRV_L3_HORN].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.L3
            edge = BezelEdge.LEFT
            tone = 0
            hitSlop = slop
            label = "HORN"
            subLabel = "L3"
            badge = ""
            setBounds(safeL, contentTop + 4f * dp, safeL + pedalW, contentTop + 4f * dp + topBtnH)
        }
        zones[ZoneId.DRV_LT_BRAKE].apply {
            kind = ZoneKind.ANALOG_SLIDER_Y
            buttonMask = 0
            edge = BezelEdge.LEFT
            tone = 0
            hitSlop = slop
            label = "BRAKE"
            subLabel = "LT"
            badge = ""
            setBounds(safeL, zones[ZoneId.DRV_L3_HORN].bottom + gap, safeL + pedalW, safeB - 4f * dp)
        }

        // Right: Exit Car (Y) above tall Gas (RT) slider with cruise-lock notch
        zones[ZoneId.DRV_Y_EXIT].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.Y
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = slop
            label = "EXIT"
            subLabel = ""
            badge = "Y"
            setBounds(safeR - pedalW, contentTop + 4f * dp, safeR, contentTop + 4f * dp + topBtnH)
        }
        zones[ZoneId.DRV_RT_GAS].apply {
            kind = ZoneKind.GAS_CRUISE_SLIDER
            buttonMask = 0
            edge = BezelEdge.RIGHT
            tone = 1
            hitSlop = slop
            label = "GAS"
            subLabel = "RT"
            badge = ""
            setBounds(safeR - pedalW, zones[ZoneId.DRV_Y_EXIT].bottom + gap, safeR, safeB - 4f * dp)
        }

        // Middle upper row: Drive-By (LB+RB) + Handbrake (RB)
        val midL = zones[ZoneId.DRV_LT_BRAKE].right + 12f * dp
        val midR = zones[ZoneId.DRV_RT_GAS].left - 12f * dp
        val midW = (midR - midL).coerceAtLeast(180f * dp)
        val actH = (contentH * 0.21f).coerceIn(48f * dp, 64f * dp)
        val actY = contentTop + (contentH * 0.06f).coerceAtLeast(8f * dp)
        val actW = ((midW - gap * 1.4f) * 0.46f).coerceIn(96f * dp, 156f * dp)

        zones[ZoneId.DRV_COMBO_DRIVEBY].apply {
            kind = ZoneKind.COMBO_BUTTON
            buttonMask = Buttons.LB or Buttons.RB
            edge = BezelEdge.TOP
            tone = 0
            hitSlop = slop
            label = "DRIVE-BY"
            subLabel = "LB+RB"
            badge = ""
            setBounds(midL, actY, midL + actW, actY + actH)
        }
        zones[ZoneId.DRV_RB_HANDBRAKE].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = Buttons.RB
            edge = BezelEdge.RIGHT
            tone = 0
            hitSlop = slop
            label = "H-BRAKE"
            subLabel = "RB"
            badge = ""
            setBounds(midR - actW, actY, midR, actY + actH)
        }

        // Wide horizontal Steer bar along lower center
        val steerH = (contentH * 0.42f).coerceIn(104f * dp, 140f * dp)
        val steerB = safeB - 6f * dp
        val steerT = steerB - steerH
        zones[ZoneId.DRV_STEER_BAR].apply {
            kind = ZoneKind.ANALOG_SLIDER_X_CENTERED
            buttonMask = 0
            edge = BezelEdge.BOTTOM
            tone = 0
            hitSlop = slop
            label = "STEER"
            subLabel = ""
            badge = ""
            setBounds(midL, steerT, midR, steerB)
        }

        // Gyro toggle pill mounted cleanly at top-right shoulder of the Steer bar
        val gyroW = (midW * 0.24f).coerceIn(76f * dp, 96f * dp)
        val gyroH = (steerH * 0.27f).coerceIn(28f * dp, 34f * dp)
        zones[ZoneId.DRV_GYRO_TOGGLE].apply {
            kind = ZoneKind.GYRO_TOGGLE
            buttonMask = 0
            edge = BezelEdge.BOTTOM
            tone = 1
            hitSlop = 6f * dp
            label = "GYRO"
            subLabel = ""
            badge = ""
            setBounds(midR - gyroW - 8f * dp, steerT + 8f * dp, midR - 8f * dp, steerT + 8f * dp + gyroH)
        }
    }

    private fun configureTopButton(
        id: Int,
        mask: Int,
        label: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        tone: Int,
        dp: Float,
    ) {
        zones[id].apply {
            kind = ZoneKind.DIGITAL_BUTTON
            buttonMask = mask
            edge = BezelEdge.TOP
            this.tone = tone
            hitSlop = 4f * dp
            this.label = label
            subLabel = ""
            badge = ""
            setBounds(x, y, x + w, y + h)
        }
    }
}
