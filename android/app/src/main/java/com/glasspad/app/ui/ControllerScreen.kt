package com.glasspad.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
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
import com.glasspad.app.data.ControlKind
import com.glasspad.app.data.ControlStyle
import com.glasspad.app.data.LayoutProfile
import com.glasspad.app.input.ActiveLayout
import com.glasspad.app.input.BezelEdge
import com.glasspad.app.input.Buttons
import com.glasspad.app.input.ControllerState
import com.glasspad.app.input.GtaMode
import com.glasspad.app.input.MultiTouchDispatcher
import kotlin.math.abs

@Composable
fun ControllerScreen(
    profile: LayoutProfile,
    state: ControllerState,
    layout: ActiveLayout,
    dispatcher: MultiTouchDispatcher,
    onBackHome: () -> Unit,
    onGyroStateChanged: (Boolean) -> Unit,
) {
    val textMeasurer = rememberTextMeasurer()
    val painter = remember(textMeasurer) { GlassPainter(textMeasurer) }
    val density = LocalDensity.current.density

    var activeGtaMode by remember(profile.id) { mutableStateOf(state.gtaMode) }
    var gyroEnabled by remember(profile.id) { mutableStateOf(state.gyroEnabled) }

    LaunchedEffect(profile.id) {
        state.onHomeRequested = onBackHome
        state.onGtaModeChanged = { next ->
            activeGtaMode = next
            onGyroStateChanged(state.gyroEnabled && profile.hasSubModes && next == GtaMode.DRIVING)
        }
        state.onGyroToggled = { enabled ->
            gyroEnabled = enabled
            onGyroStateChanged(enabled && profile.hasSubModes && state.gtaMode == GtaMode.DRIVING)
        }
    }

    val driveTarget = if (profile.hasSubModes && activeGtaMode == GtaMode.DRIVING) 1f else 0f
    val driveProgress by animateFloatAsState(
        targetValue = driveTarget,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "gtaModeMorph",
    )

    val primaryColor = ObsidianTheme.primaryFor(profile.themeKey)
    val secondaryColor = ObsidianTheme.secondaryFor(profile.themeKey)

    // Frame clock running only while bezel pulses fade or 3D keycap springs settle (zero idle OLED drain)
    val animTick = remember { mutableLongStateOf(0L) }
    val version = state.version.longValue
    LaunchedEffect(version) {
        var keepTicking = true
        var lastNanos = 0L
        while (keepTicking) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = nanos
                val now = SystemClock.uptimeMillis()
                var active = false

                for (i in 0 until BezelEdge.COUNT) {
                    if (now - state.edgePulseMs[i] < 360L) {
                        active = true
                        break
                    }
                }
                for (i in 0 until layout.zoneCount) {
                    val target = if (state.zonePressed[i]) 1f else 0f
                    val cur = state.zonePressAnim[i]
                    val diff = target - cur
                    if (abs(diff) > 0.015f) {
                        val speed = if (target > cur) 26f else 18f
                        state.zonePressAnim[i] = (cur + diff * (speed * dt).coerceAtMost(1f)).coerceIn(0f, 1f)
                        active = true
                    } else {
                        state.zonePressAnim[i] = target
                    }
                }

                animTick.longValue = now
                keepTicking = active
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianTheme.OledBlack),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val v = state.version.longValue
            val nowMs = animTick.longValue.takeIf { it > 0L } ?: SystemClock.uptimeMillis()
            val depth3d = state.settings.depth3d

            if (layout.width <= 0f || layout.height <= 0f || layout.currentProfile?.id != profile.id) {
                layout.compute(profile, size.width, size.height, density)
                layout.rebuildHitOrder(activeGtaMode)
            }

            // 1. Subtle bezel-edge glow pulse
            painter.drawBezelPulses(
                scope = this,
                nowMs = nowMs,
                pulseMs = state.edgePulseMs,
                pulseTone = state.edgePulseTone,
                primary = primaryColor,
                secondary = secondaryColor,
                intensity = state.settings.bezelGlowIntensity,
            )

            // 2. Render all active controls (with smooth On Foot <-> Driving morph for GTA V)
            for (i in 0 until layout.zoneCount) {
                val z = layout.zones[i]
                if (!z.active) continue

                val alpha: Float
                val shiftY: Float
                if (profile.hasSubModes && z.modeGroup == 1) {
                    alpha = 1f - driveProgress
                    shiftY = -10f * density * driveProgress
                } else if (profile.hasSubModes && z.modeGroup == 2) {
                    alpha = driveProgress
                    shiftY = 10f * density * (1f - driveProgress)
                } else {
                    alpha = 1f
                    shiftY = 0f
                }
                if (alpha <= 0.01f) continue

                val accent = ObsidianTheme.accentForTone(profile.themeKey, z.tone)
                val press = state.zonePressAnim[i]

                withTransform({
                    if (shiftY != 0f) translate(left = 0f, top = shiftY)
                }) {
                    when (z.kind) {
                        ControlKind.BUTTON,
                        ControlKind.COMBO -> {
                            if (z.style == ControlStyle.PILL || z.inTopBar) {
                                painter.drawPill(this, z, accent, press, alpha, depth3d)
                            } else {
                                painter.drawActionPad(this, z, accent, press, alpha, depth3d)
                            }
                        }

                        ControlKind.SLIDER_Y -> {
                            painter.drawVerticalSlider(
                                scope = this,
                                z = z,
                                accent = accent,
                                value = state.zoneValue[i],
                                press = press,
                                alpha = alpha,
                                depth3d = depth3d,
                                cruiseLocked = z.cruiseNotch && state.cruiseLocked,
                            )
                        }

                        ControlKind.STEER_BAR -> {
                            painter.drawSteerBar(
                                scope = this,
                                z = z,
                                accent = accent,
                                secondary = secondaryColor,
                                steerValue = state.steer,
                                touchActive = state.steerTouchActive,
                                gyroEnabled = gyroEnabled,
                                gyroL = layout.gyroLeft,
                                gyroT = layout.gyroTop,
                                gyroR = layout.gyroRight,
                                gyroB = layout.gyroBottom,
                                alpha = alpha,
                                depth3d = depth3d,
                            )
                        }

                        ControlKind.STICK_LEFT -> {
                            val active = state.moveActive && state.moveZoneIndex == i
                            painter.drawStick(
                                scope = this,
                                z = z,
                                accent = accent,
                                active = active,
                                originX = state.moveOriginX,
                                originY = state.moveOriginY,
                                thumbX = state.moveThumbX,
                                thumbY = state.moveThumbY,
                                alpha = alpha,
                                depth3d = depth3d,
                            )
                        }

                        ControlKind.STICK_RIGHT -> {
                            val active = state.lookActive && state.lookZoneIndex == i
                            painter.drawStick(
                                scope = this,
                                z = z,
                                accent = accent,
                                active = active,
                                originX = state.lookOriginX,
                                originY = state.lookOriginY,
                                thumbX = state.lookThumbX,
                                thumbY = state.lookThumbY,
                                alpha = alpha,
                                depth3d = depth3d,
                            )
                        }

                        ControlKind.DPAD -> {
                            painter.drawDpad(this, z, accent, state.zoneDpadMask[i], press, alpha, depth3d)
                        }

                        ControlKind.TOUCHPAD -> {
                            painter.drawTouchpad(this, z, accent, press, alpha, depth3d)
                        }
                    }
                }
            }

            // 3. Top Chrome: Low-opacity ‹ HOME pill, GTA V ON FOOT/DRIVING morph pill, DEMO pill
            drawGameplayChrome(
                painter = painter,
                state = state,
                layout = layout,
                primary = primaryColor,
                secondary = secondaryColor,
                hasSubModes = profile.hasSubModes,
                driveProgress = driveProgress,
                depth3d = depth3d,
            )

            // 4. Subtle hardware LB / RB indicators when Volume Up / Down are pressed
            val hwMask = state.hardwareButtonsMask
            if ((hwMask and Buttons.LB) != 0) {
                painter.drawTextCentered(
                    scope = this,
                    text = if (profile.themeKey == com.glasspad.app.data.ThemeKey.DUALSENSE) "L1" else "LB",
                    cx = layout.homeLeft + 14f * density,
                    cy = layout.homeBottom + 10f * density,
                    style = ObsidianTheme.PillStyle,
                    styleTag = 5,
                    color = primaryColor,
                )
            }
            if ((hwMask and Buttons.RB) != 0) {
                painter.drawTextCentered(
                    scope = this,
                    text = if (profile.themeKey == com.glasspad.app.data.ThemeKey.DUALSENSE) "R1" else "RB",
                    cx = layout.demoRight - 14f * density,
                    cy = layout.demoBottom + 10f * density,
                    style = ObsidianTheme.PillStyle,
                    styleTag = 5,
                    color = secondaryColor,
                )
            }

            // 5. Minimal offline DEMO active-input telemetry whisper along bottom center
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

        // Raw MotionEvent overlay for zero-allocation 5+ finger multi-touch
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                RawMultiTouchView(context, profile, state, layout, dispatcher, density)
            },
            update = { view ->
                view.updateProfile(profile)
            },
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGameplayChrome(
    painter: GlassPainter,
    state: ControllerState,
    layout: ActiveLayout,
    primary: Color,
    secondary: Color,
    hasSubModes: Boolean,
    driveProgress: Float,
    depth3d: Float,
) {
    // Low-opacity ‹ HOME pill (top-left)
    val homeAlpha = if (state.homePressed) 0.95f else 0.56f
    val homeH = layout.homeBottom - layout.homeTop
    painter.drawProjectedKeycap(
        scope = this,
        l = layout.homeLeft, t = layout.homeTop, r = layout.homeRight, b = layout.homeBottom,
        radius = homeH * 0.5f,
        accent = Color.White,
        press = if (state.homePressed) 1f else 0f,
        alpha = homeAlpha,
        depth3d = depth3d * 0.55f,
        maxSkirtDp = 2.0f,
    ) { _, _, _, cy ->
        painter.iconDrawer.draw(
            scope = this,
            icon = GlassIcon.BACK_CHEVRON,
            cx = layout.homeLeft + 13f * density,
            cy = cy,
            iconSizePx = 13f * density,
            color = ObsidianTheme.TextPrimary.copy(alpha = 0.90f),
        )
        painter.drawTextCentered(
            scope = this,
            text = "HOME",
            cx = (layout.homeLeft + layout.homeRight) * 0.5f + 6f * density,
            cy = cy,
            style = ObsidianTheme.SubLabelStyle,
            styleTag = 1,
            color = ObsidianTheme.TextPrimary.copy(alpha = 0.92f),
        )
    }

    // GTA V top-center ON FOOT / DRIVING morph pill
    if (hasSubModes) {
        val ml = layout.modeLeft
        val mt = layout.modeTop
        val mr = layout.modeRight
        val mb = layout.modeBottom
        val mh = mb - mt
        val mw = mr - ml
        painter.drawProjectedKeycap(this, ml, mt, mr, mb, mh * 0.5f, secondary, 0f, 0.94f, depth3d * 0.65f, maxSkirtDp = 2.2f) { capT, capB, _, cy ->
            val pad = 3f * density
            val thumbW = (mw - pad * 2f) * 0.5f
            val thumbL = ml + pad + thumbW * driveProgress
            painter.drawProjectedKeycap(
                scope = this,
                l = thumbL, t = capT + pad, r = thumbL + thumbW, b = capB - pad,
                radius = (capB - capT - pad * 2f) * 0.5f,
                accent = if (driveProgress > 0.5f) secondary else primary,
                press = 0.85f,
                alpha = 0.95f,
                depth3d = 0f,
            )
            painter.drawTextCentered(
                this, "ON FOOT", ml + mw * 0.25f, cy, ObsidianTheme.SubLabelStyle, 7,
                (if (driveProgress < 0.5f) ObsidianTheme.TextPrimary else ObsidianTheme.TextMuted).copy(alpha = if (driveProgress < 0.5f) 0.98f else 0.62f),
            )
            painter.drawTextCentered(
                this, "DRIVING", ml + mw * 0.75f, cy, ObsidianTheme.SubLabelStyle, 7,
                (if (driveProgress >= 0.5f) ObsidianTheme.TextPrimary else ObsidianTheme.TextMuted).copy(alpha = if (driveProgress >= 0.5f) 0.98f else 0.62f),
            )
        }
    }

    // Compact top-right DEMO pill
    val dl = layout.demoLeft
    val dt = layout.demoTop
    val dr = layout.demoRight
    val db = layout.demoBottom
    val dh = db - dt
    painter.drawProjectedKeycap(this, dl, dt, dr, db, dh * 0.5f, secondary, 0f, 0.78f, depth3d * 0.45f, maxSkirtDp = 1.8f) { _, _, _, cy ->
        drawCircle(secondary.copy(alpha = 0.90f), 2.8f * density, Offset(dl + 12f * density, cy))
        painter.drawTextCentered(this, "DEMO", (dl + dr) * 0.5f + 5f * density, cy, ObsidianTheme.SubLabelStyle, 1, ObsidianTheme.TextPrimary.copy(alpha = 0.88f))
    }
}

@SuppressLint("ViewConstructor")
private class RawMultiTouchView(
    context: Context,
    private var profile: LayoutProfile,
    private val state: ControllerState,
    private val layout: ActiveLayout,
    private val dispatcher: MultiTouchDispatcher,
    private val density: Float,
) : View(context) {
    init {
        isFocusable = false
        isClickable = false
        isLongClickable = false
    }

    fun updateProfile(next: LayoutProfile) {
        if (profile.id != next.id) {
            profile = next
            if (width > 0 && height > 0) {
                recompute(rootWindowInsets)
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recompute(rootWindowInsets)
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        if (width > 0 && height > 0) {
            recompute(insets)
        }
        return super.onApplyWindowInsets(insets)
    }

    private fun recompute(insets: WindowInsets?) {
        var insetL = 0f
        var insetT = 0f
        var insetR = 0f
        var insetB = 0f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && insets != null) {
            insets.displayCutout?.let { cutout ->
                insetL = cutout.safeInsetLeft.toFloat()
                insetT = cutout.safeInsetTop.toFloat()
                insetR = cutout.safeInsetRight.toFloat()
                insetB = cutout.safeInsetBottom.toFloat()
            }
        }
        layout.compute(profile, width.toFloat(), height.toFloat(), density, insetL, insetT, insetR, insetB)
        layout.rebuildHitOrder(state.gtaMode)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        return dispatcher.onTouchEvent(event)
    }
}
