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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import com.glasspad.app.input.BezelEdge
import com.glasspad.app.input.DpadBits
import com.glasspad.app.input.RuntimeZone
import kotlin.math.abs
import kotlin.math.min

/**
 * Zero-allocation Obsidian Glass 3D Projected Keycap & HUD Canvas renderer.
 * Every control projects physically outward from the #0A0B0E OLED screen with:
 * 1. Recessed dark outer socket/well
 * 2. Soft drop shadow underneath
 * 3. Visible lower skirt/thickness (3dp-4dp scaled by depth3d)
 * 4. Raised top keycap with vertical lighting gradient + crisp 1px top specular rim
 * 5. Physical depression on press (translationY = skirt * press + scale 0.95)
 */
class GlassPainter(
    private val textMeasurer: TextMeasurer,
    val iconDrawer: GlassIconDrawer = GlassIconDrawer(),
) {
    private val squirclePath = Path()
    private val labelCache = HashMap<Long, TextLayoutResult>(96)
    private var lastTelemetryText: String = ""
    private var lastTelemetryLayout: TextLayoutResult? = null

    fun clearTextCache() {
        labelCache.clear()
        lastTelemetryText = ""
        lastTelemetryLayout = null
    }

    private fun buildSquircle(l: Float, t: Float, r: Float, b: Float, radius: Float): Path {
        val w = (r - l).coerceAtLeast(1f)
        val h = (b - t).coerceAtLeast(1f)
        val rad = radius.coerceIn(0f, min(w, h) * 0.48f)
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

    /**
     * Core 3D projected keycap surface drawer.
     * [press] smoothly animates `0f` (raised) -> `1f` (physically depressed into socket).
     */
    fun drawProjectedKeycap(
        scope: DrawScope,
        l: Float,
        t: Float,
        r: Float,
        b: Float,
        radius: Float,
        accent: Color,
        press: Float,
        alpha: Float,
        depth3d: Float,
        maxSkirtDp: Float = 3.6f,
        isLightbarTop: Boolean = false,
        content: DrawScope.(capTop: Float, capBottom: Float, cx: Float, cy: Float) -> Unit = { _, _, _, _ -> },
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val clampedPress = press.coerceIn(0f, 1f)
        val clampedDepth = depth3d.coerceIn(0f, 1f)
        val skirtMaxPx = maxSkirtDp * density * clampedDepth
        val currentOffset = skirtMaxPx * clampedPress
        val w = r - l
        val h = b - t
        val cx = (l + r) * 0.5f
        val cy = (t + b) * 0.5f

        // 1. Recessed dark outer socket/well (visible when depth3d > 0.05)
        if (clampedDepth > 0.05f) {
            val socketPad = (2.2f * density * clampedDepth).coerceAtLeast(1f)
            val socketPath = buildSquircle(l - socketPad, t - socketPad, r + socketPad, b + socketPad + skirtMaxPx * 0.45f, radius + socketPad * 0.65f)
            drawPath(socketPath, ObsidianTheme.SocketFill.copy(alpha = 0.85f * alpha * clampedDepth))
            drawPath(socketPath, Color.White.copy(alpha = 0.045f * alpha * clampedDepth), style = Stroke(width = 1f))
        }

        // 2. Soft drop shadow underneath raised keycap (flattens as keycap depresses)
        val lift = 1f - clampedPress
        if (clampedDepth > 0.05f && lift > 0.05f) {
            val shadowDrop = (skirtMaxPx + 3.5f * density * clampedDepth) * lift
            val shadowPath = buildSquircle(l - 1f * density, t + shadowDrop * 0.55f, r + 1f * density, b + shadowDrop, radius)
            drawPath(shadowPath, Color.Black.copy(alpha = 0.48f * lift * clampedDepth * alpha))
        }

        val scale = 1f - (0.048f * clampedPress)
        withTransform({
            scale(scale, scale, pivot = Offset(cx, cy))
        }) {
            val capT = t + currentOffset
            val capB = b + currentOffset
            val capBaseB = b + skirtMaxPx * 0.92f

            // 3. Lower skirt / physical bevel thickness
            if (clampedDepth > 0.05f && capBaseB > capB + 0.5f) {
                val skirtPath = buildSquircle(l, capT + radius * 0.4f, r, capBaseB, radius)
                val skirtColor = Color(
                    red = ObsidianTheme.CapSkirt.red * (1f - clampedPress * 0.2f) + accent.red * (clampedPress * 0.16f),
                    green = ObsidianTheme.CapSkirt.green * (1f - clampedPress * 0.2f) + accent.green * (clampedPress * 0.16f),
                    blue = ObsidianTheme.CapSkirt.blue * (1f - clampedPress * 0.2f) + accent.blue * (clampedPress * 0.16f),
                    alpha = 0.94f * alpha,
                )
                drawPath(skirtPath, skirtColor)
                // Crisp subtle bottom edge catchlight on the skirt
                drawLine(
                    color = accent.copy(alpha = (if (clampedPress > 0.3f) 0.45f else 0.10f) * alpha * clampedDepth),
                    start = Offset(l + radius * 0.6f, capBaseB - 0.5f),
                    end = Offset(r - radius * 0.6f, capBaseB - 0.5f),
                    strokeWidth = 1f,
                    cap = StrokeCap.Round,
                )
            }

            // 4. Raised keycap top surface with vertical lighting gradient
            val capPath = buildSquircle(l, capT, r, capB, radius)
            val topLight = (0.095f + clampedPress * 0.06f) * alpha
            val botLight = (0.032f + clampedPress * 0.05f) * alpha
            drawPath(
                path = capPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = topLight), Color.White.copy(alpha = botLight)),
                    startY = capT,
                    endY = capB,
                ),
            )

            // Active accent radial glow when pressed
            if (clampedPress > 0.02f) {
                drawPath(
                    path = capPath,
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.30f * clampedPress * alpha), accent.copy(alpha = 0f)),
                        center = Offset(cx, (capT + capB) * 0.5f),
                        radius = maxOf(w, h) * 0.72f,
                    ),
                )
            }

            // Crisp perimeter rim (lights up with theme accent glow on press)
            val borderAlpha = (0.12f + clampedPress * 0.68f) * alpha
            val borderColor = if (clampedPress > 0.08f) accent.copy(alpha = borderAlpha) else Color.White.copy(alpha = borderAlpha)
            drawPath(capPath, borderColor, style = Stroke(width = if (clampedPress > 0.15f) 1.3f * density else 1f))

            // 1px top-edge specular hairline rim
            val specInset = (radius * 0.55f).coerceIn(4f, w * 0.35f)
            val specColor = if (isLightbarTop) accent else Color.White
            val specAlpha = (if (isLightbarTop) 0.75f else (0.42f + clampedPress * 0.35f)) * alpha
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, specColor.copy(alpha = specAlpha), specColor.copy(alpha = specAlpha), Color.Transparent),
                    startX = l + specInset,
                    endX = r - specInset,
                ),
                start = Offset(l + specInset, capT + 0.6f),
                end = Offset(r - specInset, capT + 0.6f),
                strokeWidth = if (isLightbarTop) 1.8f * density else 1f,
                cap = StrokeCap.Round,
            )

            content(this, capT, capB, cx, (capT + capB) * 0.5f)
        }
    }

    /**
     * Draws a primary 3D keycap button with custom 24x24 vector icon, minimal label,
     * and tiny 25%-opacity corner prompt badge (e.g. A/B/X/Y).
     */
    fun drawActionPad(
        scope: DrawScope,
        z: RuntimeZone,
        accent: Color,
        press: Float,
        alpha: Float,
        depth3d: Float,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val radius = min(z.width, z.height) * 0.30f
        val isLarge = min(z.width, z.height) > 74f * density
        val iconDp = if (z.label.isEmpty()) 22f else if (isLarge) 22f else 19f

        drawProjectedKeycap(this, z.left, z.top, z.right, z.bottom, radius, accent, press, alpha, depth3d, maxSkirtDp = 3.8f) { capT, capB, cx, cy ->
            val fg = if (press > 0.2f) accent else ObsidianTheme.TextPrimary.copy(alpha = 0.90f)
            val icon = z.icon
            if (icon != null) {
                val iconY = if (z.label.isNotEmpty()) cy - (capB - capT) * 0.12f else cy
                iconDrawer.draw(this, icon, cx, iconY, iconDp * density, fg.copy(alpha = fg.alpha * alpha))
                if (z.label.isNotEmpty()) {
                    drawTextCentered(
                        scope = this,
                        text = z.label,
                        cx = cx,
                        cy = cy + (capB - capT) * 0.24f,
                        style = ObsidianTheme.SubLabelStyle,
                        styleTag = 1,
                        color = (if (press > 0.2f) ObsidianTheme.TextPrimary else ObsidianTheme.TextMuted).copy(alpha = (if (press > 0.2f) 0.96f else 0.65f) * alpha),
                    )
                }
            } else if (z.label.isNotEmpty()) {
                // Classic Xbox letter face buttons (A/B/X/Y)
                drawTextCentered(
                    scope = this,
                    text = z.label,
                    cx = cx,
                    cy = cy,
                    style = ObsidianTheme.CardTitleStyle,
                    styleTag = 8,
                    color = fg.copy(alpha = fg.alpha * alpha),
                )
            }

            if (z.badge.isNotEmpty()) {
                val bl = measureCached(z.badge, ObsidianTheme.BadgeStyle, 3)
                drawText(
                    textLayoutResult = bl,
                    color = ObsidianTheme.BadgeAlpha25.copy(alpha = (0.25f + press * 0.35f) * alpha),
                    topLeft = Offset(z.right - bl.size.width - 7f * density, capT + 5f * density),
                )
            }
        }
    }

    fun drawPill(
        scope: DrawScope,
        z: RuntimeZone,
        accent: Color,
        press: Float,
        alpha: Float,
        depth3d: Float,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val radius = z.height * 0.42f
        val skirtDp = if (z.compact) 2.2f else 3.0f
        drawProjectedKeycap(this, z.left, z.top, z.right, z.bottom, radius, accent, press, alpha, depth3d, maxSkirtDp = skirtDp) { capT, _, cx, cy ->
            val fg = (if (press > 0.2f) accent else ObsidianTheme.TextPrimary).copy(alpha = (if (press > 0.2f) 1f else 0.86f) * alpha)
            val hasSub = z.subLabel.isNotEmpty() && !z.compact
            val icon = z.icon
            val showIcon = icon != null && z.width > (if (z.compact) 68f else 74f) * density

            if (showIcon && icon != null) {
                val iconPx = (if (z.compact) 12.5f else 15f) * density
                val iconCx = z.left + (if (z.compact) 12f else 16f) * density
                iconDrawer.draw(this, icon, iconCx, cy, iconPx, fg)
                val textCx = (iconCx + iconPx * 0.55f + z.right) * 0.5f - (if (z.badge.isNotEmpty()) 4f * density else 0f)
                if (hasSub) {
                    drawTextCentered(this, z.label, textCx, cy - 5f * density, ObsidianTheme.LabelStyle, 2, ObsidianTheme.TextPrimary.copy(alpha = 0.90f * alpha))
                    drawTextCentered(this, z.subLabel, textCx, cy + 6f * density, ObsidianTheme.SubLabelStyle, 1, (if (press > 0.2f) accent else ObsidianTheme.TextMuted).copy(alpha = 0.68f * alpha))
                } else {
                    drawTextCentered(this, z.label, textCx, cy, if (z.compact) ObsidianTheme.SubLabelStyle else ObsidianTheme.LabelStyle, if (z.compact) 1 else 2, ObsidianTheme.TextPrimary.copy(alpha = (if (press > 0.2f) 1f else 0.86f) * alpha))
                }
            } else {
                val textY = if (hasSub) cy - 4.5f * density else cy
                drawTextCentered(this, z.label, cx, textY, if (z.compact) ObsidianTheme.SubLabelStyle else ObsidianTheme.LabelStyle, if (z.compact) 1 else 2, ObsidianTheme.TextPrimary.copy(alpha = (if (press > 0.2f) 1f else 0.86f) * alpha))
                if (hasSub) {
                    drawTextCentered(this, z.subLabel, cx, cy + 6f * density, ObsidianTheme.SubLabelStyle, 1, (if (press > 0.2f) accent else ObsidianTheme.TextMuted).copy(alpha = 0.68f * alpha))
                }
            }

            if (z.badge.isNotEmpty()) {
                val bl = measureCached(z.badge, ObsidianTheme.BadgeStyle, 3)
                drawText(
                    textLayoutResult = bl,
                    color = ObsidianTheme.BadgeAlpha25.copy(alpha = (0.25f + press * 0.35f) * alpha),
                    topLeft = Offset(z.right - bl.size.width - 7f * density, capT + 4f * density),
                )
            }
        }
    }

    fun drawTouchpad(
        scope: DrawScope,
        z: RuntimeZone,
        accent: Color,
        press: Float,
        alpha: Float,
        depth3d: Float,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        drawProjectedKeycap(
            scope = this,
            l = z.left, t = z.top, r = z.right, b = z.bottom,
            radius = 16f * density,
            accent = accent,
            press = press,
            alpha = alpha,
            depth3d = depth3d,
            maxSkirtDp = 3.2f,
            isLightbarTop = true,
        ) { capT, capB, cx, cy ->
            // Subtle tactile dot texture on DualSense touchpad
            val spacingX = z.width * 0.14f
            val spacingY = (capB - capT) * 0.22f
            for (rIdx in -1..1) {
                for (cIdx in -2..2) {
                    drawCircle(
                        color = Color.White.copy(alpha = (if (press > 0.2f) 0.14f else 0.06f) * alpha),
                        radius = 1.2f * density,
                        center = Offset(cx + cIdx * spacingX, cy + rIdx * spacingY),
                    )
                }
            }
            if (z.label.isNotEmpty()) {
                drawTextCentered(
                    scope = this,
                    text = z.label,
                    cx = cx,
                    cy = capB - 12f * density,
                    style = ObsidianTheme.SubLabelStyle,
                    styleTag = 1,
                    color = ObsidianTheme.TextMuted.copy(alpha = 0.55f * alpha),
                )
            }
        }
    }

    fun drawDpad(
        scope: DrawScope,
        z: RuntimeZone,
        accent: Color,
        dirMask: Int,
        press: Float,
        alpha: Float,
        depth3d: Float,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val sizeMin = min(z.width, z.height)
        val arm = sizeMin * 0.34f
        val halfArm = arm * 0.5f
        val cx = z.centerX
        val cy = z.centerY
        val ext = sizeMin * 0.48f

        // Recessed circular housing socket
        drawCircle(ObsidianTheme.SocketFill.copy(alpha = 0.85f * alpha), sizeMin * 0.52f, Offset(cx, cy + 1f * density))
        drawCircle(Color.White.copy(alpha = 0.06f * alpha), sizeMin * 0.52f, Offset(cx, cy + 1f * density), style = Stroke(width = 1f))

        // 4 projected physical arms
        val upP = if ((dirMask and DpadBits.UP) != 0) 1f else 0f
        val dnP = if ((dirMask and DpadBits.DOWN) != 0) 1f else 0f
        val lfP = if ((dirMask and DpadBits.LEFT) != 0) 1f else 0f
        val rtP = if ((dirMask and DpadBits.RIGHT) != 0) 1f else 0f

        drawProjectedKeycap(this, cx - halfArm, cy - ext, cx + halfArm, cy - halfArm + 2f * density, 7f * density, accent, upP, alpha, depth3d, maxSkirtDp = 2.6f) { _, _, ax, ay ->
            drawLine(if (upP > 0.5f) accent else Color.White.copy(alpha = 0.45f * alpha), Offset(ax - 4f * density, ay + 2f * density), Offset(ax, ay - 3f * density), 1.5f * density, StrokeCap.Round)
            drawLine(if (upP > 0.5f) accent else Color.White.copy(alpha = 0.45f * alpha), Offset(ax + 4f * density, ay + 2f * density), Offset(ax, ay - 3f * density), 1.5f * density, StrokeCap.Round)
        }
        drawProjectedKeycap(this, cx - halfArm, cy + halfArm - 2f * density, cx + halfArm, cy + ext, 7f * density, accent, dnP, alpha, depth3d, maxSkirtDp = 2.6f) { _, _, ax, ay ->
            drawLine(if (dnP > 0.5f) accent else Color.White.copy(alpha = 0.45f * alpha), Offset(ax - 4f * density, ay - 2f * density), Offset(ax, ay + 3f * density), 1.5f * density, StrokeCap.Round)
            drawLine(if (dnP > 0.5f) accent else Color.White.copy(alpha = 0.45f * alpha), Offset(ax + 4f * density, ay - 2f * density), Offset(ax, ay + 3f * density), 1.5f * density, StrokeCap.Round)
        }
        drawProjectedKeycap(this, cx - ext, cy - halfArm, cx - halfArm + 2f * density, cy + halfArm, 7f * density, accent, lfP, alpha, depth3d, maxSkirtDp = 2.6f) { _, _, ax, ay ->
            drawLine(if (lfP > 0.5f) accent else Color.White.copy(alpha = 0.45f * alpha), Offset(ax + 2f * density, ay - 4f * density), Offset(ax - 3f * density, ay), 1.5f * density, StrokeCap.Round)
            drawLine(if (lfP > 0.5f) accent else Color.White.copy(alpha = 0.45f * alpha), Offset(ax + 2f * density, ay + 4f * density), Offset(ax - 3f * density, ay), 1.5f * density, StrokeCap.Round)
        }
        drawProjectedKeycap(this, cx + halfArm - 2f * density, cy - halfArm, cx + ext, cy + halfArm, 7f * density, accent, rtP, alpha, depth3d, maxSkirtDp = 2.6f) { _, _, ax, ay ->
            drawLine(if (rtP > 0.5f) accent else Color.White.copy(alpha = 0.45f * alpha), Offset(ax - 2f * density, ay - 4f * density), Offset(ax + 3f * density, ay), 1.5f * density, StrokeCap.Round)
            drawLine(if (rtP > 0.5f) accent else Color.White.copy(alpha = 0.45f * alpha), Offset(ax - 2f * density, ay + 4f * density), Offset(ax + 3f * density, ay), 1.5f * density, StrokeCap.Round)
        }
        drawCircle(ObsidianTheme.CapSkirt.copy(alpha = 0.9f * alpha), halfArm * 0.72f, Offset(cx, cy + press * 1.2f * density))
    }

    fun drawVerticalSlider(
        scope: DrawScope,
        z: RuntimeZone,
        accent: Color,
        value: Float,
        press: Float,
        alpha: Float,
        depth3d: Float,
        cruiseLocked: Boolean = false,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val radius = min(z.width * 0.40f, 18f * density)
        val clampedVal = value.coerceIn(0f, 1f)
        val effectivePress = if (cruiseLocked) maxOf(press, 0.75f) else press

        drawProjectedKeycap(this, z.left, z.top, z.right, z.bottom, radius, accent, effectivePress * 0.65f, alpha, depth3d, maxSkirtDp = 3.2f) { capT, capB, cx, cy ->
            val h = capB - capT
            val innerPath = buildSquircle(z.left + 1f, capT + 1f, z.right - 1f, capB - 1f, radius - 1f)
            clipPath(innerPath) {
                if (clampedVal > 0.01f) {
                    val fillH = h * clampedVal
                    val fillTop = capB - fillH
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = (if (cruiseLocked) 0.58f else 0.44f) * alpha), accent.copy(alpha = 0.14f * alpha)),
                            startY = fillTop,
                            endY = capB,
                        ),
                        topLeft = Offset(z.left, fillTop),
                        size = Size(z.width, fillH),
                    )
                    drawLine(
                        color = accent.copy(alpha = 0.95f * alpha),
                        start = Offset(z.left + 5f * density, fillTop),
                        end = Offset(z.right - 5f * density, fillTop),
                        strokeWidth = 2f * density,
                        cap = StrokeCap.Round,
                    )
                }

                if (z.cruiseNotch) {
                    val notchY = capT + h * 0.13f
                    drawLine(
                        color = (if (cruiseLocked) accent else Color.White).copy(alpha = (if (cruiseLocked) 0.95f else 0.30f) * alpha),
                        start = Offset(z.left + 7f * density, notchY),
                        end = Offset(z.right - 7f * density, notchY),
                        strokeWidth = 1.5f * density,
                        cap = StrokeCap.Round,
                    )
                    drawTextCentered(
                        scope = this,
                        text = if (cruiseLocked) "LOCK" else "CRUISE",
                        cx = cx,
                        cy = capT + h * 0.068f,
                        style = ObsidianTheme.SubLabelStyle,
                        styleTag = 1,
                        color = (if (cruiseLocked) ObsidianTheme.TextPrimary else ObsidianTheme.TextMuted).copy(alpha = (if (cruiseLocked) 0.95f else 0.48f) * alpha),
                    )
                }
            }

            // Subtle graduation ticks
            for (i in 1..4) {
                val ty = capT + (h * i) / 5f
                val tw = if (i == 2) 11f * density else 6f * density
                drawLine(Color.White.copy(alpha = 0.09f * alpha), Offset(cx - tw * 0.5f, ty), Offset(cx + tw * 0.5f, ty), 1f, StrokeCap.Round)
            }

            val icon = z.icon
            val fg = if (effectivePress > 0.2f || cruiseLocked) accent else ObsidianTheme.TextPrimary.copy(alpha = 0.84f)
            if (icon != null) {
                iconDrawer.draw(this, icon, cx, cy - 12f * density, 19f * density, fg.copy(alpha = fg.alpha * alpha))
            }
            if (z.label.isNotEmpty()) {
                drawTextCentered(this, z.label, cx, cy + 11f * density, ObsidianTheme.SubLabelStyle, 1, ObsidianTheme.TextPrimary.copy(alpha = 0.80f * alpha))
            }
            if (z.subLabel.isNotEmpty()) {
                drawTextCentered(this, z.subLabel, cx, capB - 13f * density, ObsidianTheme.SubLabelStyle, 1, ObsidianTheme.TextMuted.copy(alpha = 0.58f * alpha))
            }
        }
    }

    fun drawSteerBar(
        scope: DrawScope,
        z: RuntimeZone,
        accent: Color,
        secondary: Color,
        steerValue: Float,
        touchActive: Boolean,
        gyroEnabled: Boolean,
        gyroL: Float,
        gyroT: Float,
        gyroR: Float,
        gyroB: Float,
        alpha: Float,
        depth3d: Float,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val active = touchActive || (gyroEnabled && abs(steerValue) > 0.04f)
        drawProjectedKeycap(this, z.left, z.top, z.right, z.bottom, 22f * density, accent, if (active) 0.35f else 0f, alpha, depth3d, maxSkirtDp = 3.2f) { capT, capB, cx, cy ->
            val trackY = cy + 6f * density
            val maxSpan = z.width * 0.43f

            drawLine(Color.White.copy(alpha = 0.14f * alpha), Offset(cx - maxSpan, trackY), Offset(cx + maxSpan, trackY), 2f * density, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.34f * alpha), Offset(cx, trackY - 12f * density), Offset(cx, trackY + 12f * density), 1.5f * density, StrokeCap.Round)

            val px = cx + steerValue.coerceIn(-1f, 1f) * maxSpan
            if (abs(steerValue) > 0.01f) {
                val fillL = min(cx, px)
                val fillR = maxOf(cx, px)
                drawRoundRect(
                    color = accent.copy(alpha = 0.45f * alpha),
                    topLeft = Offset(fillL, trackY - 7f * density),
                    size = Size((fillR - fillL).coerceAtLeast(2f), 14f * density),
                    cornerRadius = CornerRadius(7f * density),
                )
            }

            // Projected 3D steering puck cap
            val puckR = 17f * density
            drawCircle(ObsidianTheme.SocketFill.copy(alpha = 0.9f * alpha), puckR + 2f * density, Offset(px, trackY + 2f * density * depth3d))
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF262B36).copy(alpha = alpha), Color(0xFF12151C).copy(alpha = alpha)),
                    startY = trackY - puckR,
                    endY = trackY + puckR,
                ),
                radius = puckR,
                center = Offset(px, trackY),
            )
            drawCircle((if (active) accent else Color.White).copy(alpha = (if (active) 0.9f else 0.36f) * alpha), puckR, Offset(px, trackY), style = Stroke(width = 1.6f * density))
            iconDrawer.draw(this, GlassIcon.STEERING_ARC, px, trackY, 17f * density, ObsidianTheme.TextPrimary.copy(alpha = 0.90f * alpha))

            drawTextCentered(
                scope = this,
                text = if (gyroEnabled) "STEER · TILT" else "STEER",
                cx = z.left + 44f * density,
                cy = capT + 18f * density,
                style = ObsidianTheme.SubLabelStyle,
                styleTag = 1,
                color = ObsidianTheme.TextMuted.copy(alpha = 0.65f * alpha),
            )
        }

        // Integrated GYRO toggle pill
        drawProjectedKeycap(this, gyroL, gyroT, gyroR, gyroB, (gyroB - gyroT) * 0.5f, secondary, if (gyroEnabled) 0.85f else 0f, alpha, depth3d, maxSkirtDp = 2.2f) { _, _, gx, gy ->
            val fg = (if (gyroEnabled) secondary else ObsidianTheme.TextMuted).copy(alpha = (if (gyroEnabled) 0.98f else 0.72f) * alpha)
            iconDrawer.draw(this, GlassIcon.GYRO, gyroL + 14f * density, gy, 13f * density, fg)
            drawTextCentered(this, "GYRO", gx + 7f * density, gy, ObsidianTheme.SubLabelStyle, 1, fg)
        }
    }

    /**
     * Draws a floating or fixed 3D projected thumbstick cap with concentric double-ring nub (no crosshair).
     */
    fun drawStick(
        scope: DrawScope,
        z: RuntimeZone,
        accent: Color,
        active: Boolean,
        originX: Float,
        originY: Float,
        thumbX: Float,
        thumbY: Float,
        alpha: Float,
        depth3d: Float,
    ) = with(scope) {
        if (alpha <= 0.01f) return@with
        val r = z.stickRadius
        val cx = if (active) originX else z.centerX
        val cy = if (active) originY else z.centerY
        val tx = if (active) thumbX else cx
        val ty = if (active) thumbY else cy

        // Outer spawn box only if explicitly enabled (seamless OLED for GTA V Look pad!)
        if (z.showSpawnArea) {
            val sp = buildSquircle(z.left, z.top, z.right, z.bottom, 22f * density)
            drawPath(sp, Color.White.copy(alpha = 0.02f * alpha))
            drawPath(sp, Color.White.copy(alpha = 0.055f * alpha), style = Stroke(width = 1f))
        }

        // Recessed socket ring
        drawCircle(ObsidianTheme.SocketFill.copy(alpha = (if (active) 0.72f else 0.42f) * alpha), r, Offset(cx, cy))
        drawCircle(
            color = (if (active) accent else Color.White).copy(alpha = (if (active) 0.45f else 0.11f) * alpha),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = if (active) 1.5f * density else 1f),
        )
        drawCircle(Color.White.copy(alpha = 0.06f * alpha), r * 0.28f, Offset(cx, cy), style = Stroke(width = 1f))

        // Tether stem
        if (active) {
            drawLine(accent.copy(alpha = 0.48f * alpha), Offset(cx, cy), Offset(tx, ty), 2f * density, StrokeCap.Round)
        }

        // Projected 3D thumbstick cap
        val puckR = r * 0.40f
        val liftPx = (if (active) 2.5f else 4.2f) * density * depth3d
        if (depth3d > 0.05f) {
            // Soft shadow + lower physical stem/skirt
            drawCircle(Color.Black.copy(alpha = 0.45f * depth3d * alpha), puckR * 1.03f, Offset(tx, ty + liftPx + 2f * density * depth3d))
            drawCircle(ObsidianTheme.CapSkirt.copy(alpha = 0.92f * alpha), puckR, Offset(tx, ty + liftPx * 0.65f))
        }

        val capCenterY = ty - (if (depth3d > 0.05f) liftPx * 0.35f else 0f)
        drawCircle(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF282D38).copy(alpha = 0.96f * alpha), Color(0xFF13161D).copy(alpha = 0.96f * alpha)),
                startY = capCenterY - puckR,
                endY = capCenterY + puckR,
            ),
            radius = puckR,
            center = Offset(tx, capCenterY),
        )
        if (active) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.32f * alpha), Color.Transparent),
                    center = Offset(tx, capCenterY),
                    radius = puckR,
                ),
                radius = puckR,
                center = Offset(tx, capCenterY),
            )
        }
        drawCircle(
            color = (if (active) accent else Color.White).copy(alpha = (if (active) 0.88f else 0.22f) * alpha),
            radius = puckR,
            center = Offset(tx, capCenterY),
            style = Stroke(width = if (active) 1.5f * density else 1f),
        )

        // Concentric double-ring thumb nub (strictly NO crosshair!)
        iconDrawer.draw(
            scope = this,
            icon = GlassIcon.STICK_NUB,
            cx = tx,
            cy = capCenterY,
            iconSizePx = puckR * 1.15f,
            color = (if (active) accent else ObsidianTheme.TextMuted).copy(alpha = (if (active) 0.95f else 0.50f) * alpha),
        )

        if (!active && z.label.isNotEmpty()) {
            drawTextCentered(
                scope = this,
                text = z.label,
                cx = cx,
                cy = cy + r + 11f * density,
                style = ObsidianTheme.SubLabelStyle,
                styleTag = 1,
                color = ObsidianTheme.TextMuted.copy(alpha = 0.38f * alpha),
            )
        }
    }

    fun drawBezelPulses(
        scope: DrawScope,
        nowMs: Long,
        pulseMs: LongArray,
        pulseTone: IntArray,
        primary: Color,
        secondary: Color,
        intensity: Float,
    ) = with(scope) {
        if (intensity <= 0.01f) return@with
        val w = size.width
        val h = size.height
        val glowDepth = 24f * density
        val duration = 340f

        for (edge in 0 until BezelEdge.COUNT) {
            val age = (nowMs - pulseMs[edge]).toFloat()
            if (age < 0f || age >= duration) continue
            val t = 1f - age / duration
            val a = t * t * intensity
            val color = when (pulseTone[edge]) {
                1 -> secondary
                2 -> Color.White
                3 -> ObsidianTheme.BrakeHint
                else -> primary
            }
            when (edge) {
                BezelEdge.LEFT -> drawRect(
                    Brush.horizontalGradient(listOf(color.copy(alpha = a), Color.Transparent), 0f, glowDepth),
                    Offset.Zero, Size(glowDepth, h),
                )
                BezelEdge.RIGHT -> drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, color.copy(alpha = a)), w - glowDepth, w),
                    Offset(w - glowDepth, 0f), Size(glowDepth, h),
                )
                BezelEdge.TOP -> drawRect(
                    Brush.verticalGradient(listOf(color.copy(alpha = a), Color.Transparent), 0f, glowDepth),
                    Offset.Zero, Size(w, glowDepth),
                )
                BezelEdge.BOTTOM -> drawRect(
                    Brush.verticalGradient(listOf(Color.Transparent, color.copy(alpha = a)), h - glowDepth, h),
                    Offset(0f, h - glowDepth), Size(w, glowDepth),
                )
            }
        }
    }
}
