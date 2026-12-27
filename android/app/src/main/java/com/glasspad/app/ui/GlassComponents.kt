package com.glasspad.app.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import com.glasspad.app.input.BezelEdge
import com.glasspad.app.input.TouchZone
import kotlin.math.min

/**
 * Reusable zero-allocation Obsidian Glass canvas drawing primitives.
 */
class GlassPainter(
    private val textMeasurer: TextMeasurer,
    val iconDrawer: GlassIconDrawer = GlassIconDrawer(),
) {
    private val squirclePath = Path()
    private val labelCache = HashMap<Long, TextLayoutResult>(64)
    private var lastTelemetryText: String = ""
    private var lastTelemetryLayout: TextLayoutResult? = null

    fun clearTextCache() {
        labelCache.clear()
        lastTelemetryText = ""
        lastTelemetryLayout = null
    }

    /**
     * Builds a smooth continuous squircle path into [squirclePath] (reused across draws).
     */
    private fun buildSquircle(l: Float, t: Float, r: Float, b: Float, radius: Float): Path {
        val w = (r - l).coerceAtLeast(1f)
        val h = (b - t).coerceAtLeast(1f)
        val rad = radius.coerceIn(0f, min(w, h) * 0.48f)
        // Superellipse handle factor (~0.88 gives a tactile hardware squircle feel).
        val c = rad * 0.16f

        squirclePath.reset()
        squirclePath.moveTo(l + rad, t)
        squirclePath.lineTo(r - rad, t)
        squirclePath.cubicTo(r - c, t, r, t + c, r, t + rad)
        squirclePath.lineTo(r, b - rad)
        squirclePath.cubicTo(r, b - c, r - c, b, r - rad, b)
        squirclePath.lineTo(l + rad, b)
        squirclePath.cubicTo(l + c, b, l, b - c, l, b - rad)
        squirclePath.lineTo(l, t + rad)
        squirclePath.cubicTo(l, t + c, l + c, t, l + rad, t)
        squirclePath.close()
        return squirclePath
    }

    private fun measureCached(text: String, style: TextStyle, styleTag: Int): TextLayoutResult {
        val key = (text.hashCode().toLong() shl 8) or (styleTag.toLong() and 0xFFL)
        val existing = labelCache[key]
        if (existing != null) return existing
        val measured = textMeasurer.measure(text, style)
        labelCache[key] = measured
        return measured
    }

    fun drawTelemetry(
        scope: DrawScope,
        text: String,
        cx: Float,
        cy: Float,
        color: Color,
    ) = with(scope) {
        val layout = if (text == lastTelemetryText && lastTelemetryLayout != null) {
            lastTelemetryLayout!!
        } else {
            textMeasurer.measure(text, ObsidianTheme.TelemetryStyle).also {
                lastTelemetryText = text
                lastTelemetryLayout = it
            }
        }
        drawText(
            textLayoutResult = layout,
            color = color,
            topLeft = Offset(cx - layout.size.width * 0.5f, cy - layout.size.height * 0.5f),
        )
    }

    fun drawTextCentered(
        scope: DrawScope,
        text: String,
        cx: Float,
        cy: Float,
        style: TextStyle,
        styleTag: Int,
        color: Color,
    ) = with(scope) {
        val layout = measureCached(text, style, styleTag)
        drawText(
            textLayoutResult = layout,
            color = color,
            topLeft = Offset(cx - layout.size.width * 0.5f, cy - layout.size.height * 0.5f),
        )
    }

    fun drawGlassSurface(
        scope: DrawScope,
        l: Float,
        t: Float,
        r: Float,
        b: Float,
        radius: Float,
        accent: Color,
        pressed: Boolean = false,
        alpha: Float = 1f,
        fillBoost: Float = 0f,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val path = buildSquircle(l, t, r, b, radius)
        val w = r - l
        val h = b - t

        // Base frosted glass fill (rgba(255,255,255,0.06))
        val baseFillAlpha = (0.06f + fillBoost + if (pressed) 0.08f else 0f) * alpha
        drawPath(path, Color.White.copy(alpha = baseFillAlpha))

        // Pressed subtle inner accent wash
        if (pressed || fillBoost > 0.02f) {
            val washAlpha = (if (pressed) 0.24f else fillBoost * 0.55f) * alpha
            drawPath(
                path = path,
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = washAlpha), accent.copy(alpha = 0f)),
                    center = Offset((l + r) * 0.5f, (t + b) * 0.5f),
                    radius = (maxOf(w, h) * 0.68f).coerceAtLeast(10f),
                ),
            )
        }

        // Hairline outer perimeter border
        val borderColor = if (pressed) {
            accent.copy(alpha = 0.72f * alpha)
        } else {
            ObsidianTheme.GlassBorder.copy(alpha = ObsidianTheme.GlassBorder.alpha * alpha)
        }
        drawPath(path, borderColor, style = Stroke(width = 1f))

        // Crisp 1px top specular hairline border
        val specInset = (radius * 0.58f).coerceIn(4f, w * 0.35f)
        val specAlpha = (if (pressed) 0.62f else 0.34f) * alpha
        val specBrush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = specAlpha),
                Color.White.copy(alpha = specAlpha),
                Color.Transparent,
            ),
            startX = l + specInset,
            endX = r - specInset,
        )
        drawLine(
            brush = specBrush,
            start = Offset(l + specInset, t + 0.5f),
            end = Offset(r - specInset, t + 0.5f),
            strokeWidth = 1f,
            cap = StrokeCap.Round,
        )
    }

    /**
     * Draws a primary squircle glass pad with custom 24x24 icon, minimal label,
     * and optional tiny 25%-opacity corner badge (strictly A/B/X/Y only).
     */
    fun drawActionPad(
        scope: DrawScope,
        zone: TouchZone,
        icon: GlassIcon,
        accent: Color,
        pressed: Boolean,
        alpha: Float,
        iconSizeDp: Float = 20f,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val radius = min(zone.width, zone.height) * 0.30f
        drawGlassSurface(scope, zone.left, zone.top, zone.right, zone.bottom, radius, accent, pressed, alpha)

        val iconColor = if (pressed) accent else ObsidianTheme.TextPrimary.copy(alpha = 0.88f)
        val labelY = if (zone.label.isNotEmpty()) zone.centerY + zone.height * 0.23f else zone.centerY
        val iconY = if (zone.label.isNotEmpty()) zone.centerY - zone.height * 0.11f else zone.centerY

        iconDrawer.draw(
            scope = scope,
            icon = icon,
            cx = zone.centerX,
            cy = iconY,
            iconSizePx = iconSizeDp * density,
            color = iconColor.copy(alpha = iconColor.alpha * alpha),
        )

        if (zone.label.isNotEmpty()) {
            drawTextCentered(
                scope = scope,
                text = zone.label,
                cx = zone.centerX,
                cy = labelY,
                style = ObsidianTheme.SubLabelStyle,
                styleTag = 1,
                color = (if (pressed) ObsidianTheme.TextPrimary else ObsidianTheme.TextMuted).copy(alpha = (if (pressed) 0.96f else 0.62f) * alpha),
            )
        }

        // Tiny 25%-opacity TV prompt badge ONLY for A / B / X / Y buttons
        if (zone.badge.isNotEmpty()) {
            val badgeLayout = measureCached(zone.badge, ObsidianTheme.BadgeStyle, 3)
            drawText(
                textLayoutResult = badgeLayout,
                color = ObsidianTheme.BadgeAlpha25.copy(alpha = (if (pressed) 0.55f else 0.25f) * alpha),
                topLeft = Offset(
                    zone.right - badgeLayout.size.width - 7f * density,
                    zone.top + 5f * density,
                ),
            )
        }
    }

    /**
     * Draws a compact horizontal pill button (combo pills, top strip, L3/RB/Exit/Horn).
     */
    fun drawPill(
        scope: DrawScope,
        zone: TouchZone,
        icon: GlassIcon?,
        accent: Color,
        pressed: Boolean,
        alpha: Float,
        compact: Boolean = false,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val radius = zone.height * 0.40f
        drawGlassSurface(scope, zone.left, zone.top, zone.right, zone.bottom, radius, accent, pressed, alpha)

        val fg = (if (pressed) accent else ObsidianTheme.TextPrimary).copy(alpha = (if (pressed) 1f else 0.86f) * alpha)
        val hasSub = zone.subLabel.isNotEmpty() && !compact

        if (icon != null && zone.width > 74f * density) {
            val iconPx = (if (compact) 13.5f else 15.5f) * density
            val iconCx = zone.left + (if (compact) 13f else 17f) * density
            iconDrawer.draw(scope, icon, iconCx, zone.centerY, iconPx, fg)

            val textCx = (iconCx + iconPx * 0.55f + zone.right) * 0.5f - (if (zone.badge.isNotEmpty()) 5f * density else 0f)
            if (hasSub) {
                drawTextCentered(scope, zone.label, textCx, zone.centerY - 5f * density, ObsidianTheme.LabelStyle, 2, ObsidianTheme.TextPrimary.copy(alpha = 0.90f * alpha))
                drawTextCentered(scope, zone.subLabel, textCx, zone.centerY + 6.5f * density, ObsidianTheme.SubLabelStyle, 1, (if (pressed) accent else ObsidianTheme.TextMuted).copy(alpha = 0.68f * alpha))
            } else {
                drawTextCentered(scope, zone.label, textCx, zone.centerY, if (compact) ObsidianTheme.SubLabelStyle else ObsidianTheme.LabelStyle, if (compact) 1 else 2, ObsidianTheme.TextPrimary.copy(alpha = (if (pressed) 1f else 0.84f) * alpha))
            }
        } else {
            val cy = if (hasSub) zone.centerY - 4.5f * density else zone.centerY
            drawTextCentered(scope, zone.label, zone.centerX, cy, if (compact) ObsidianTheme.SubLabelStyle else ObsidianTheme.LabelStyle, if (compact) 1 else 2, ObsidianTheme.TextPrimary.copy(alpha = (if (pressed) 1f else 0.84f) * alpha))
            if (hasSub) {
                drawTextCentered(scope, zone.subLabel, zone.centerX, zone.centerY + 6f * density, ObsidianTheme.SubLabelStyle, 1, (if (pressed) accent else ObsidianTheme.TextMuted).copy(alpha = 0.68f * alpha))
            }
        }

        if (zone.badge.isNotEmpty()) {
            val badgeLayout = measureCached(zone.badge, ObsidianTheme.BadgeStyle, 3)
            drawText(
                textLayoutResult = badgeLayout,
                color = ObsidianTheme.BadgeAlpha25.copy(alpha = (if (pressed) 0.55f else 0.25f) * alpha),
                topLeft = Offset(
                    zone.right - badgeLayout.size.width - 7f * density,
                    zone.top + 4f * density,
                ),
            )
        }
    }

    /**
     * Draws a vertical analog trigger / pedal slider with real-time fill and optional cruise-lock notch.
     */
    fun drawVerticalSlider(
        scope: DrawScope,
        zone: TouchZone,
        icon: GlassIcon,
        accent: Color,
        value: Float,
        pressed: Boolean,
        alpha: Float,
        cruiseLocked: Boolean = false,
        showCruiseNotch: Boolean = false,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val radius = min(zone.width * 0.40f, 20f * density)
        drawGlassSurface(
            scope = scope,
            l = zone.left,
            t = zone.top,
            r = zone.right,
            b = zone.bottom,
            radius = radius,
            accent = accent,
            pressed = pressed || cruiseLocked,
            alpha = alpha,
        )

        val clamped = value.coerceIn(0f, 1f)
        val path = buildSquircle(zone.left + 1f, zone.top + 1f, zone.right - 1f, zone.bottom - 1f, radius - 1f)
        clipPath(path) {
            if (clamped > 0.01f) {
                val fillH = zone.height * clamped
                val fillTop = zone.bottom - fillH
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = (if (cruiseLocked) 0.56f else 0.42f) * alpha),
                            accent.copy(alpha = 0.14f * alpha),
                        ),
                        startY = fillTop,
                        endY = zone.bottom,
                    ),
                    topLeft = Offset(zone.left, fillTop),
                    size = Size(zone.width, fillH),
                )
                // Bright analog meniscus line
                drawLine(
                    color = accent.copy(alpha = 0.92f * alpha),
                    start = Offset(zone.left + 6f * density, fillTop),
                    end = Offset(zone.right - 6f * density, fillTop),
                    strokeWidth = 2f * density,
                    cap = StrokeCap.Round,
                )
            }

            // Cruise-lock notch at top 13% of Gas slider
            if (showCruiseNotch) {
                val notchY = zone.top + zone.height * 0.13f
                drawLine(
                    color = (if (cruiseLocked) accent else Color.White).copy(alpha = (if (cruiseLocked) 0.9f else 0.28f) * alpha),
                    start = Offset(zone.left + 8f * density, notchY),
                    end = Offset(zone.right - 8f * density, notchY),
                    strokeWidth = 1.5f * density,
                    cap = StrokeCap.Round,
                )
                drawTextCentered(
                    scope = scope,
                    text = if (cruiseLocked) "LOCK" else "CRUISE",
                    cx = zone.centerX,
                    cy = zone.top + zone.height * 0.068f,
                    style = ObsidianTheme.SubLabelStyle,
                    styleTag = 1,
                    color = (if (cruiseLocked) ObsidianTheme.TextPrimary else ObsidianTheme.TextMuted).copy(alpha = (if (cruiseLocked) 0.95f else 0.48f) * alpha),
                )
            }
        }

        // Subtle horizontal graduation ticks
        val ticks = 4
        for (i in 1..ticks) {
            val ty = zone.top + (zone.height * i) / (ticks + 1)
            val tickW = if (i == 2) 12f * density else 7f * density
            drawLine(
                color = Color.White.copy(alpha = 0.09f * alpha),
                start = Offset(zone.centerX - tickW * 0.5f, ty),
                end = Offset(zone.centerX + tickW * 0.5f, ty),
                strokeWidth = 1f,
                cap = StrokeCap.Round,
            )
        }

        val iconColor = if (pressed || cruiseLocked) accent else ObsidianTheme.TextPrimary.copy(alpha = 0.80f)
        iconDrawer.draw(scope, icon, zone.centerX, zone.centerY - 12f * density, 19f * density, iconColor.copy(alpha = iconColor.alpha * alpha))
        drawTextCentered(scope, zone.label, zone.centerX, zone.centerY + 11f * density, ObsidianTheme.SubLabelStyle, 1, ObsidianTheme.TextPrimary.copy(alpha = 0.78f * alpha))
        if (zone.subLabel.isNotEmpty()) {
            drawTextCentered(scope, zone.subLabel, zone.centerX, zone.bottom - 14f * density, ObsidianTheme.SubLabelStyle, 1, ObsidianTheme.TextMuted.copy(alpha = 0.56f * alpha))
        }
    }

    /**
     * Draws the wide horizontal Driving Steer bar with center detent, live analog fill, and steering arc icon.
     */
    fun drawSteerBar(
        scope: DrawScope,
        zone: TouchZone,
        accent: Color,
        steerValue: Float,
        touchActive: Boolean,
        gyroEnabled: Boolean,
        alpha: Float,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val radius = 22f * density
        drawGlassSurface(
            scope = scope,
            l = zone.left,
            t = zone.top,
            r = zone.right,
            b = zone.bottom,
            radius = radius,
            accent = accent,
            pressed = touchActive || (gyroEnabled && kotlin.math.abs(steerValue) > 0.04f),
            alpha = alpha,
        )

        val cx = zone.centerX
        val cy = zone.centerY + 6f * density
        val maxSpan = zone.width * 0.44f
        val trackY = cy

        // Horizontal baseline rail
        drawLine(
            color = Color.White.copy(alpha = 0.14f * alpha),
            start = Offset(cx - maxSpan, trackY),
            end = Offset(cx + maxSpan, trackY),
            strokeWidth = 2f * density,
            cap = StrokeCap.Round,
        )

        // Center notch
        drawLine(
            color = Color.White.copy(alpha = 0.34f * alpha),
            start = Offset(cx, trackY - 12f * density),
            end = Offset(cx, trackY + 12f * density),
            strokeWidth = 1.5f * density,
            cap = StrokeCap.Round,
        )

        // Dynamic steering fill bar from center toward puck
        val px = cx + steerValue.coerceIn(-1f, 1f) * maxSpan
        if (kotlin.math.abs(steerValue) > 0.01f) {
            val fillL = min(cx, px)
            val fillR = maxOf(cx, px)
            drawRoundRect(
                color = accent.copy(alpha = 0.42f * alpha),
                topLeft = Offset(fillL, trackY - 8f * density),
                size = Size((fillR - fillL).coerceAtLeast(2f), 16f * density),
                cornerRadius = CornerRadius(8f * density, 8f * density),
            )
        }

        // Steering puck
        val puckR = 16f * density
        drawCircle(
            color = ObsidianTheme.OledBlack.copy(alpha = 0.90f * alpha),
            radius = puckR,
            center = Offset(px, trackY),
        )
        drawCircle(
            color = (if (touchActive || gyroEnabled) accent else Color.White).copy(alpha = (if (touchActive || gyroEnabled) 0.92f else 0.40f) * alpha),
            radius = puckR,
            center = Offset(px, trackY),
            style = Stroke(width = 1.8f * density),
        )
        iconDrawer.draw(
            scope = scope,
            icon = GlassIcon.STEERING_ARC,
            cx = px,
            cy = trackY,
            iconSizePx = 18f * density,
            color = ObsidianTheme.TextPrimary.copy(alpha = 0.88f * alpha),
        )

        // Quiet header label on left shoulder
        drawTextCentered(
            scope = scope,
            text = if (gyroEnabled) "STEER · TILT" else "STEER",
            cx = zone.left + 44f * density,
            cy = zone.top + 22f * density,
            style = ObsidianTheme.SubLabelStyle,
            styleTag = 1,
            color = ObsidianTheme.TextMuted.copy(alpha = 0.65f * alpha),
        )
    }

    /**
     * Draws a floating thumbstick / look pad (whisper outline at rest, crisp puck wherever touched).
     */
    fun drawFloatingPad(
        scope: DrawScope,
        zone: TouchZone,
        icon: GlassIcon,
        accent: Color,
        active: Boolean,
        originX: Float,
        originY: Float,
        thumbX: Float,
        thumbY: Float,
        radius: Float,
        restCx: Float,
        restCy: Float,
        alpha: Float,
        showPadBounds: Boolean = false,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with

        if (showPadBounds) {
            val path = buildSquircle(zone.left, zone.top, zone.right, zone.bottom, 22f * density)
            drawPath(path, Color.White.copy(alpha = 0.025f * alpha))
            drawPath(path, Color.White.copy(alpha = 0.06f * alpha), style = Stroke(width = 1f))
        }

        val cx = if (active) originX else restCx
        val cy = if (active) originY else restCy
        val tx = if (active) thumbX else restCx
        val ty = if (active) thumbY else restCy

        // Outer glass ring
        drawCircle(
            color = Color.White.copy(alpha = (if (active) 0.07f else 0.03f) * alpha),
            radius = radius,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = (if (active) accent else Color.White).copy(alpha = (if (active) 0.45f else 0.11f) * alpha),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = if (active) 1.5f * density else 1f),
        )

        // Subtle inner deadzone reference ring
        drawCircle(
            color = Color.White.copy(alpha = (if (active) 0.10f else 0.05f) * alpha),
            radius = radius * 0.24f,
            center = Offset(cx, cy),
            style = Stroke(width = 1f),
        )

        // Vector tether when displaced
        if (active) {
            drawLine(
                color = accent.copy(alpha = 0.45f * alpha),
                start = Offset(cx, cy),
                end = Offset(tx, ty),
                strokeWidth = 1.5f * density,
                cap = StrokeCap.Round,
            )
        }

        // Thumb puck
        val puckR = radius * 0.36f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (active) accent else Color.White).copy(alpha = (if (active) 0.36f else 0.08f) * alpha),
                    Color.White.copy(alpha = 0.04f * alpha),
                ),
                center = Offset(tx, ty),
                radius = puckR,
            ),
            radius = puckR,
            center = Offset(tx, ty),
        )
        drawCircle(
            color = (if (active) accent else Color.White).copy(alpha = (if (active) 0.85f else 0.18f) * alpha),
            radius = puckR,
            center = Offset(tx, ty),
            style = Stroke(width = 1.2f * density),
        )

        if (!active) {
            iconDrawer.draw(
                scope = scope,
                icon = icon,
                cx = cx,
                cy = cy,
                iconSizePx = 17f * density,
                color = ObsidianTheme.TextMuted.copy(alpha = 0.38f * alpha),
            )
            drawTextCentered(
                scope = scope,
                text = zone.label,
                cx = cx,
                cy = cy + radius + 12f * density,
                style = ObsidianTheme.SubLabelStyle,
                styleTag = 1,
                color = ObsidianTheme.TextMuted.copy(alpha = 0.34f * alpha),
            )
        }
    }

    /**
     * Draws subtle OLED bezel-edge glow pulses fading smoothly over ~340ms on button/trigger presses.
     */
    fun drawBezelPulses(
        scope: DrawScope,
        nowMs: Long,
        pulseMs: LongArray,
        pulseTone: IntArray,
        primary: Color,
        secondary: Color,
    ) = with(scope) {
        val w = size.width
        val h = size.height
        val glowDepth = 22f * density
        val duration = 340f

        for (edge in 0 until BezelEdge.COUNT) {
            val age = (nowMs - pulseMs[edge]).toFloat()
            if (age < 0f || age >= duration) continue
            val t = 1f - age / duration
            val a = t * t * 0.42f
            val color = when (pulseTone[edge]) {
                1 -> secondary
                2 -> Color.White
                else -> primary
            }
            when (edge) {
                BezelEdge.LEFT -> drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(color.copy(alpha = a), Color.Transparent),
                        startX = 0f,
                        endX = glowDepth,
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(glowDepth, h),
                )

                BezelEdge.RIGHT -> drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, color.copy(alpha = a)),
                        startX = w - glowDepth,
                        endX = w,
                    ),
                    topLeft = Offset(w - glowDepth, 0f),
                    size = Size(glowDepth, h),
                )

                BezelEdge.TOP -> drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = a), Color.Transparent),
                        startY = 0f,
                        endY = glowDepth,
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(w, glowDepth),
                )

                BezelEdge.BOTTOM -> drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, color.copy(alpha = a)),
                        startY = h - glowDepth,
                        endY = h,
                    ),
                    topLeft = Offset(0f, h - glowDepth),
                    size = Size(w, glowDepth),
                )
            }
        }
    }
}
