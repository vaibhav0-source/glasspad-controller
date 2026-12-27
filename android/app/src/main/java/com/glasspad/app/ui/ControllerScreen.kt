package com.glasspad.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.viewinterop.AndroidView
import com.glasspad.app.input.BezelEdge
import com.glasspad.app.input.Buttons
import com.glasspad.app.input.ControllerState
import com.glasspad.app.input.GameProfile
import com.glasspad.app.input.GtaMode
import com.glasspad.app.input.LayoutZones
import com.glasspad.app.input.MultiTouchDispatcher
import com.glasspad.app.input.ZoneId

@Composable
fun ControllerScreen(
    state: ControllerState,
    layout: LayoutZones,
    dispatcher: MultiTouchDispatcher,
    onGyroStateChanged: (Boolean) -> Unit,
) {
    val textMeasurer = rememberTextMeasurer()
    val painter = remember(textMeasurer) { GlassPainter(textMeasurer) }
    val density = LocalDensity.current.density

    var activeProfile by remember { mutableStateOf(state.profile) }
    var activeGtaMode by remember { mutableStateOf(state.gtaMode) }
    var gyroEnabled by remember { mutableStateOf(state.gyroEnabled) }

    LaunchedEffect(state) {
        state.onProfileChanged = { next ->
            activeProfile = next
            onGyroStateChanged(state.gyroEnabled && next == GameProfile.VINEWOOD_DUSK && state.gtaMode == GtaMode.DRIVING)
        }
        state.onGtaModeChanged = { next ->
            activeGtaMode = next
            onGyroStateChanged(state.gyroEnabled && state.profile == GameProfile.VINEWOOD_DUSK && next == GtaMode.DRIVING)
        }
        state.onGyroToggled = { enabled ->
            gyroEnabled = enabled
            onGyroStateChanged(enabled && state.profile == GameProfile.VINEWOOD_DUSK && state.gtaMode == GtaMode.DRIVING)
        }
    }

    // Smooth morph transitions between profiles and GTA On Foot <-> Driving.
    val profileTarget = if (activeProfile == GameProfile.QUEENS_CRIMSON) 0f else 1f
    val profileProgress by animateFloatAsState(
        targetValue = profileTarget,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "profileMorph",
    )

    val driveTarget = if (activeGtaMode == GtaMode.DRIVING) 1f else 0f
    val driveProgress by animateFloatAsState(
        targetValue = driveTarget,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "gtaModeMorph",
    )

    val primaryColor by animateColorAsState(
        targetValue = ObsidianTheme.primaryFor(activeProfile),
        animationSpec = tween(durationMillis = 280),
        label = "primaryAccent",
    )
    val secondaryColor by animateColorAsState(
        targetValue = ObsidianTheme.secondaryFor(activeProfile),
        animationSpec = tween(durationMillis = 280),
        label = "secondaryAccent",
    )

    // Frame clock that only ticks while a bezel glow pulse is fading out (zero idle OLED drain).
    val pulseTick = remember { mutableLongStateOf(0L) }
    val version = state.version.longValue
    LaunchedEffect(version) {
        val now = SystemClock.uptimeMillis()
        var active = false
        for (i in 0 until BezelEdge.COUNT) {
            if (now - state.edgePulseMs[i] < 360L) {
                active = true
                break
            }
        }
        while (active) {
            withFrameNanos {
                val t = SystemClock.uptimeMillis()
                pulseTick.longValue = t
                active = false
                for (i in 0 until BezelEdge.COUNT) {
                    if (t - state.edgePulseMs[i] < 360L) {
                        active = true
                        break
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianTheme.OledBlack),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read monotonic counters strictly in draw phase so touch moves skip recomposition.
            @Suppress("UNUSED_VARIABLE")
            val v = state.version.longValue
            val nowMs = pulseTick.longValue.takeIf { it > 0L } ?: SystemClock.uptimeMillis()

            if (layout.width <= 0f || layout.height <= 0f) {
                layout.compute(size.width, size.height, density)
            }

            // 1. Subtle bezel-edge glow pulse on press
            painter.drawBezelPulses(
                scope = this,
                nowMs = nowMs,
                pulseMs = state.edgePulseMs,
                pulseTone = state.edgePulseTone,
                primary = primaryColor,
                secondary = secondaryColor,
            )

            // 2. Game layout layers with smooth morphing
            val crimsonAlpha = 1f - profileProgress
            val vinewoodAlpha = profileProgress

            if (crimsonAlpha > 0.01f) {
                val s = 0.96f + 0.04f * crimsonAlpha
                withTransform({
                    scale(s, s, pivot = Offset(size.width * 0.5f, size.height * 0.55f))
                }) {
                    drawQueensCrimson(painter, state, layout, crimsonAlpha)
                }
            }

            if (vinewoodAlpha > 0.01f) {
                val footAlpha = vinewoodAlpha * (1f - driveProgress)
                val drvAlpha = vinewoodAlpha * driveProgress
                if (footAlpha > 0.01f) {
                    val shiftY = -12f * density * driveProgress
                    withTransform({
                        translate(left = 0f, top = shiftY)
                        val s = 0.96f + 0.04f * (1f - driveProgress)
                        scale(s, s, pivot = Offset(size.width * 0.5f, size.height * 0.55f))
                    }) {
                        drawVinewoodOnFoot(painter, state, layout, footAlpha)
                    }
                }
                if (drvAlpha > 0.01f) {
                    val shiftY = 12f * density * (1f - driveProgress)
                    withTransform({
                        translate(left = 0f, top = shiftY)
                        val s = 0.96f + 0.04f * driveProgress
                        scale(s, s, pivot = Offset(size.width * 0.5f, size.height * 0.55f))
                    }) {
                        drawVinewoodDriving(painter, state, layout, drvAlpha, gyroEnabled)
                    }
                }
            }

            // 3. Shared top bar: Profile switcher pill, Vinewood mode toggle, DEMO status pill
            drawTopChrome(
                painter = painter,
                state = state,
                layout = layout,
                primary = primaryColor,
                secondary = secondaryColor,
                vinewoodAlpha = vinewoodAlpha,
                driveProgress = driveProgress,
            )

            // 4. Subtle hardware LB / RB indicators when Volume Up / Down are held
            val hwMask = state.hardwareButtonsMask
            if ((hwMask and Buttons.LB) != 0) {
                painter.drawTextCentered(
                    scope = this,
                    text = "LB",
                    cx = layout.get(ZoneId.PROFILE_SWITCH).left + 14f * density,
                    cy = layout.get(ZoneId.PROFILE_SWITCH).bottom + 10f * density,
                    style = ObsidianTheme.PillStyle,
                    styleTag = 5,
                    color = primaryColor,
                )
            }
            if ((hwMask and Buttons.RB) != 0) {
                painter.drawTextCentered(
                    scope = this,
                    text = "RB",
                    cx = layout.demoPillRight - 14f * density,
                    cy = layout.demoPillBottom + 10f * density,
                    style = ObsidianTheme.PillStyle,
                    styleTag = 5,
                    color = secondaryColor,
                )
            }

            // 5. Minimal offline DEMO active-input readout along bottom center
            val summary = state.buildActiveSummary()
            if (summary.isNotEmpty()) {
                painter.drawTelemetry(
                    scope = this,
                    text = summary,
                    cx = size.width * 0.5f,
                    cy = size.height - 9f * density,
                    color = ObsidianTheme.TextMuted.copy(alpha = 0.72f),
                )
            }
        }

        // Raw MotionEvent overlay for true zero-allocation 5+ finger multi-touch
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                RawMultiTouchView(context, layout, dispatcher, density)
            },
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTopChrome(
    painter: GlassPainter,
    state: ControllerState,
    layout: LayoutZones,
    primary: Color,
    secondary: Color,
    vinewoodAlpha: Float,
    driveProgress: Float,
) {
    // Profile switcher pill (top-left)
    val sw = layout.get(ZoneId.PROFILE_SWITCH)
    val swRadius = sw.height * 0.5f
    painter.drawGlassSurface(this, sw.left, sw.top, sw.right, sw.bottom, swRadius, primary, state.zonePressed[ZoneId.PROFILE_SWITCH], 1f)
    drawCircle(primary, 3.6f * density, Offset(sw.left + 14f * density, sw.centerY))
    val profileTitle = if (state.profile == GameProfile.QUEENS_CRIMSON) "CRIMSON" else "VINEWOOD"
    painter.drawTextCentered(
        scope = this,
        text = profileTitle,
        cx = sw.centerX + 5f * density,
        cy = sw.centerY,
        style = ObsidianTheme.PillStyle,
        styleTag = 4,
        color = ObsidianTheme.TextPrimary.copy(alpha = 0.92f),
    )

    // Vinewood Dusk On Foot / Driving segmented toggle pill (top-center)
    if (vinewoodAlpha > 0.01f) {
        val tg = layout.get(ZoneId.GTA_MODE_TOGGLE)
        val tgRadius = tg.height * 0.5f
        painter.drawGlassSurface(this, tg.left, tg.top, tg.right, tg.bottom, tgRadius, secondary, false, vinewoodAlpha)
        val pad = 3f * density
        val thumbW = (tg.width - pad * 2f) * 0.5f
        val thumbL = tg.left + pad + thumbW * driveProgress
        painter.drawGlassSurface(
            scope = this,
            l = thumbL,
            t = tg.top + pad,
            r = thumbL + thumbW,
            b = tg.bottom - pad,
            radius = (tg.height - pad * 2f) * 0.5f,
            accent = if (driveProgress > 0.5f) secondary else primary,
            pressed = true,
            alpha = vinewoodAlpha * 0.92f,
        )
        painter.drawTextCentered(
            scope = this,
            text = "ON FOOT",
            cx = tg.left + tg.width * 0.25f,
            cy = tg.centerY,
            style = ObsidianTheme.SubLabelStyle,
            styleTag = 7,
            color = (if (driveProgress < 0.5f) ObsidianTheme.TextPrimary else ObsidianTheme.TextMuted).copy(alpha = vinewoodAlpha * (if (driveProgress < 0.5f) 0.98f else 0.65f)),
        )
        painter.drawTextCentered(
            scope = this,
            text = "DRIVING",
            cx = tg.left + tg.width * 0.75f,
            cy = tg.centerY,
            style = ObsidianTheme.SubLabelStyle,
            styleTag = 7,
            color = (if (driveProgress >= 0.5f) ObsidianTheme.TextPrimary else ObsidianTheme.TextMuted).copy(alpha = vinewoodAlpha * (if (driveProgress >= 0.5f) 0.98f else 0.65f)),
        )
    }

    // Compact top-right DEMO status pill
    val dl = layout.demoPillLeft
    val dt = layout.demoPillTop
    val dr = layout.demoPillRight
    val db = layout.demoPillBottom
    val dRadius = (db - dt) * 0.5f
    painter.drawGlassSurface(this, dl, dt, dr, db, dRadius, secondary, false, 1f)
    drawCircle(secondary.copy(alpha = 0.92f), 3.0f * density, Offset(dl + 13f * density, (dt + db) * 0.5f))
    painter.drawTextCentered(
        scope = this,
        text = "DEMO",
        cx = (dl + dr) * 0.5f + 5f * density,
        cy = (dt + db) * 0.5f,
        style = ObsidianTheme.PillStyle,
        styleTag = 4,
        color = ObsidianTheme.TextPrimary.copy(alpha = 0.88f),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawQueensCrimson(
    painter: GlassPainter,
    state: ControllerState,
    layout: LayoutZones,
    alpha: Float,
) {
    val primary = ObsidianTheme.CrimsonPrimary
    val secondary = ObsidianTheme.CrimsonSecondary

    // Top utility strip: Scan (R3), Heal (Down), Camera (Up), Map, Pause
    painter.drawPill(this, layout.get(ZoneId.SM_TOP_SCAN), GlassIcon.SCAN, secondary, state.zonePressed[ZoneId.SM_TOP_SCAN], alpha, compact = true)
    painter.drawPill(this, layout.get(ZoneId.SM_TOP_HEAL), GlassIcon.HEAL, secondary, state.zonePressed[ZoneId.SM_TOP_HEAL], alpha, compact = true)
    painter.drawPill(this, layout.get(ZoneId.SM_TOP_CAM), GlassIcon.CAMERA, Color.White, state.zonePressed[ZoneId.SM_TOP_CAM], alpha, compact = true)
    painter.drawPill(this, layout.get(ZoneId.SM_TOP_MAP), GlassIcon.MAP, Color.White, state.zonePressed[ZoneId.SM_TOP_MAP], alpha, compact = true)
    painter.drawPill(this, layout.get(ZoneId.SM_TOP_PAUSE), GlassIcon.PAUSE, Color.White, state.zonePressed[ZoneId.SM_TOP_PAUSE], alpha, compact = true)

    // Left edge Aim (LT)
    painter.drawVerticalSlider(
        scope = this,
        zone = layout.get(ZoneId.SM_LT_AIM),
        icon = GlassIcon.AIM_RETICLE,
        accent = secondary,
        value = state.zoneValue[ZoneId.SM_LT_AIM],
        pressed = state.zonePressed[ZoneId.SM_LT_AIM],
        alpha = alpha,
    )

    // Left floating Move thumbstick + Perch/Dive (L3) pill
    val moveZone = layout.get(ZoneId.SM_MOVE_PAD)
    painter.drawFloatingPad(
        scope = this,
        zone = moveZone,
        icon = GlassIcon.LOOK,
        accent = primary,
        active = state.moveActive,
        originX = state.moveOriginX,
        originY = state.moveOriginY,
        thumbX = state.moveThumbX,
        thumbY = state.moveThumbY,
        radius = layout.stickRadius,
        restCx = moveZone.left + moveZone.width * 0.42f,
        restCy = moveZone.top + moveZone.height * 0.54f,
        alpha = alpha,
    )
    painter.drawPill(this, layout.get(ZoneId.SM_L3), GlassIcon.PERCH, secondary, state.zonePressed[ZoneId.SM_L3], alpha)

    // Right edge Shoot / Gadget Wheel (RB) + tall Swing / Sprint (RT) slider
    painter.drawPill(this, layout.get(ZoneId.SM_RB_GADGET), GlassIcon.GADGET_WHEEL, secondary, state.zonePressed[ZoneId.SM_RB_GADGET], alpha)
    painter.drawVerticalSlider(
        scope = this,
        zone = layout.get(ZoneId.SM_RT_SWING),
        icon = GlassIcon.WEB_SWING_ARC,
        accent = primary,
        value = state.zoneValue[ZoneId.SM_RT_SWING],
        pressed = state.zonePressed[ZoneId.SM_RT_SWING],
        alpha = alpha,
    )

    // Combo pills above the arc
    painter.drawPill(this, layout.get(ZoneId.SM_COMBO_FINISHER), GlassIcon.COMBO_FINISHER, primary, state.zonePressed[ZoneId.SM_COMBO_FINISHER], alpha)
    painter.drawPill(this, layout.get(ZoneId.SM_COMBO_YANK), GlassIcon.COMBO_YANK, secondary, state.zonePressed[ZoneId.SM_COMBO_YANK], alpha)
    painter.drawPill(this, layout.get(ZoneId.SM_COMBO_SUIT), GlassIcon.COMBO_SUIT, primary, state.zonePressed[ZoneId.SM_COMBO_SUIT], alpha)

    // Right thumb arc: Large Attack (X), Jump/Web Zip (A), Dodge (B), Web Strike (Y)
    painter.drawActionPad(this, layout.get(ZoneId.SM_X_ATTACK), GlassIcon.ATTACK_STRIKE, primary, state.zonePressed[ZoneId.SM_X_ATTACK], alpha, iconSizeDp = 24f)
    painter.drawActionPad(this, layout.get(ZoneId.SM_A_JUMP), GlassIcon.WEB_ZIP, secondary, state.zonePressed[ZoneId.SM_A_JUMP], alpha, iconSizeDp = 20f)
    painter.drawActionPad(this, layout.get(ZoneId.SM_B_DODGE), GlassIcon.DODGE_CHEVRON, primary, state.zonePressed[ZoneId.SM_B_DODGE], alpha, iconSizeDp = 20f)
    painter.drawActionPad(this, layout.get(ZoneId.SM_Y_STRIKE), GlassIcon.WEB_STRIKE, secondary, state.zonePressed[ZoneId.SM_Y_STRIKE], alpha, iconSizeDp = 19f)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawVinewoodOnFoot(
    painter: GlassPainter,
    state: ControllerState,
    layout: LayoutZones,
    alpha: Float,
) {
    val primary = ObsidianTheme.VinewoodPrimary
    val secondary = ObsidianTheme.VinewoodSecondary

    // Left Weapon Wheel (LB) + Aim (LT) bar
    painter.drawPill(this, layout.get(ZoneId.GTA_LB_WEAPON), GlassIcon.WEAPON_WHEEL, primary, state.zonePressed[ZoneId.GTA_LB_WEAPON], alpha)
    painter.drawVerticalSlider(
        scope = this,
        zone = layout.get(ZoneId.GTA_LT_AIM),
        icon = GlassIcon.AIM_RETICLE,
        accent = primary,
        value = state.zoneValue[ZoneId.GTA_LT_AIM],
        pressed = state.zonePressed[ZoneId.GTA_LT_AIM],
        alpha = alpha,
    )

    // Left floating Move thumbstick
    val moveZone = layout.get(ZoneId.GTA_MOVE_PAD)
    painter.drawFloatingPad(
        scope = this,
        zone = moveZone,
        icon = GlassIcon.LOOK,
        accent = primary,
        active = state.moveActive,
        originX = state.moveOriginX,
        originY = state.moveOriginY,
        thumbX = state.moveThumbX,
        thumbY = state.moveThumbY,
        radius = layout.stickRadius,
        restCx = moveZone.centerX,
        restCy = moveZone.top + moveZone.height * 0.56f,
        alpha = alpha,
    )

    // Right Look pad (behind action cluster)
    val lookZone = layout.get(ZoneId.GTA_LOOK_PAD)
    painter.drawFloatingPad(
        scope = this,
        zone = lookZone,
        icon = GlassIcon.LOOK,
        accent = secondary,
        active = state.lookActive,
        originX = state.lookOriginX,
        originY = state.lookOriginY,
        thumbX = state.lookThumbX,
        thumbY = state.lookThumbY,
        radius = layout.lookRadius,
        restCx = lookZone.left + lookZone.width * 0.24f,
        restCy = lookZone.top + lookZone.height * 0.58f,
        alpha = alpha,
        showPadBounds = true,
    )

    // Special (L3+R3) + Cover (RB)
    painter.drawPill(this, layout.get(ZoneId.GTA_COMBO_SPECIAL), GlassIcon.SPECIAL, primary, state.zonePressed[ZoneId.GTA_COMBO_SPECIAL], alpha)
    painter.drawPill(this, layout.get(ZoneId.GTA_RB_COVER), GlassIcon.COVER, secondary, state.zonePressed[ZoneId.GTA_RB_COVER], alpha)

    // Right action cluster
    painter.drawActionPad(this, layout.get(ZoneId.GTA_A_SPRINT), GlassIcon.SPRINT, secondary, state.zonePressed[ZoneId.GTA_A_SPRINT], alpha, iconSizeDp = 21f)
    painter.drawActionPad(this, layout.get(ZoneId.GTA_X_JUMP), GlassIcon.JUMP, primary, state.zonePressed[ZoneId.GTA_X_JUMP], alpha, iconSizeDp = 19f)
    painter.drawActionPad(this, layout.get(ZoneId.GTA_B_RELOAD), GlassIcon.RELOAD, primary, state.zonePressed[ZoneId.GTA_B_RELOAD], alpha, iconSizeDp = 19f)
    painter.drawActionPad(this, layout.get(ZoneId.GTA_Y_ENTER), GlassIcon.CAR_ENTER, secondary, state.zonePressed[ZoneId.GTA_Y_ENTER], alpha, iconSizeDp = 19f)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawVinewoodDriving(
    painter: GlassPainter,
    state: ControllerState,
    layout: LayoutZones,
    alpha: Float,
    gyroEnabled: Boolean,
) {
    val primary = ObsidianTheme.VinewoodPrimary
    val secondary = ObsidianTheme.VinewoodSecondary

    // Left: Horn (L3) + Brake (LT) pedal
    painter.drawPill(this, layout.get(ZoneId.DRV_L3_HORN), GlassIcon.HORN, primary, state.zonePressed[ZoneId.DRV_L3_HORN], alpha)
    painter.drawVerticalSlider(
        scope = this,
        zone = layout.get(ZoneId.DRV_LT_BRAKE),
        icon = GlassIcon.BRAKE_BARS,
        accent = ObsidianTheme.BrakeHint,
        value = state.zoneValue[ZoneId.DRV_LT_BRAKE],
        pressed = state.zonePressed[ZoneId.DRV_LT_BRAKE],
        alpha = alpha,
    )

    // Right: Exit Car (Y) + Gas (RT) slider with cruise-lock notch
    painter.drawPill(this, layout.get(ZoneId.DRV_Y_EXIT), GlassIcon.CAR_EXIT, secondary, state.zonePressed[ZoneId.DRV_Y_EXIT], alpha)
    painter.drawVerticalSlider(
        scope = this,
        zone = layout.get(ZoneId.DRV_RT_GAS),
        icon = GlassIcon.THROTTLE_BARS,
        accent = secondary,
        value = state.zoneValue[ZoneId.DRV_RT_GAS],
        pressed = state.zonePressed[ZoneId.DRV_RT_GAS],
        alpha = alpha,
        cruiseLocked = state.cruiseLocked,
        showCruiseNotch = true,
    )

    // Center upper pills: Drive-By (LB+RB) + Handbrake (RB)
    painter.drawPill(this, layout.get(ZoneId.DRV_COMBO_DRIVEBY), GlassIcon.DRIVE_BY, primary, state.zonePressed[ZoneId.DRV_COMBO_DRIVEBY], alpha)
    painter.drawPill(this, layout.get(ZoneId.DRV_RB_HANDBRAKE), GlassIcon.HANDBRAKE, primary, state.zonePressed[ZoneId.DRV_RB_HANDBRAKE], alpha)

    // Wide horizontal Steer bar + integrated Gyro toggle pill
    painter.drawSteerBar(
        scope = this,
        zone = layout.get(ZoneId.DRV_STEER_BAR),
        accent = primary,
        steerValue = state.steer,
        touchActive = state.steerTouchActive,
        gyroEnabled = gyroEnabled,
        alpha = alpha,
    )
    painter.drawPill(
        scope = this,
        zone = layout.get(ZoneId.DRV_GYRO_TOGGLE),
        icon = GlassIcon.GYRO,
        accent = secondary,
        pressed = gyroEnabled,
        alpha = alpha,
        compact = true,
    )
}

/**
 * Thin Android View sitting over the Canvas to deliver raw MotionEvents straight to
 * [MultiTouchDispatcher] with zero Compose pointer-pipeline allocation overhead.
 */
@SuppressLint("ViewConstructor")
private class RawMultiTouchView(
    context: Context,
    private val layout: LayoutZones,
    private val dispatcher: MultiTouchDispatcher,
    private val density: Float,
) : View(context) {
    init {
        isFocusable = false
        isClickable = false
        isLongClickable = false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        var insetL = 0f
        var insetT = 0f
        var insetR = 0f
        var insetB = 0f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            rootWindowInsets?.displayCutout?.let { cutout ->
                insetL = cutout.safeInsetLeft.toFloat()
                insetT = cutout.safeInsetTop.toFloat()
                insetR = cutout.safeInsetRight.toFloat()
                insetB = cutout.safeInsetBottom.toFloat()
            }
        }
        layout.compute(w.toFloat(), h.toFloat(), density, insetL, insetT, insetR, insetB)
    }

    override fun onApplyWindowInsets(insets: android.view.WindowInsets): android.view.WindowInsets {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && width > 0 && height > 0) {
            insets.displayCutout?.let { cutout ->
                layout.compute(
                    width.toFloat(),
                    height.toFloat(),
                    density,
                    cutout.safeInsetLeft.toFloat(),
                    cutout.safeInsetTop.toFloat(),
                    cutout.safeInsetRight.toFloat(),
                    cutout.safeInsetBottom.toFloat(),
                )
            }
        }
        return super.onApplyWindowInsets(insets)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        return dispatcher.onTouchEvent(event)
    }
}
