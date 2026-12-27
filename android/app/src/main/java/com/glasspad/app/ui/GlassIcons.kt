package com.glasspad.app.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

enum class GlassIcon {
    // Shared / sticks / triggers
    STICK_NUB,
    AIM_RETICLE,
    DPAD_CROSS,
    STEERING_ARC,
    THROTTLE_BARS,
    BRAKE_BARS,
    FIRE_TRIGGER,

    // Spider-Man: Queens Crimson
    WEB_PENDULUM,
    ATTACK_STRIKE,
    WEB_ZIP_ARC,
    DODGE_CHEVRON,
    IMPACT_CHEVRON,
    GADGET_WHEEL,
    PERCH,
    COMBO_FINISHER,
    COMBO_YANK,
    COMBO_SUIT,
    SCAN,
    HEAL,
    CAMERA,
    MAP,
    PAUSE,

    // GTA V: Vinewood Dusk
    CAR_SEDAN,
    CAR_EXIT_SEDAN,
    HANDBRAKE,
    DRIVE_BY,
    HORN,
    SPRINT,
    JUMP,
    RELOAD,
    COVER,
    WEAPON_WHEEL,
    SPECIAL,
    PHONE_MINIMAL,
    GYRO,

    // Xbox Series & PS5 DualSense
    XBOX_RING,
    PS_TOUCHPAD,
    PS_TRIANGLE,
    PS_CIRCLE,
    PS_CROSS,
    PS_SQUARE,
    VIEW_PAGES,
    MENU_LINES,
    SHOULDER_BAR,

    // UI / Home / Editor (zero Material icons)
    GEAR,
    BACK_CHEVRON,
    PLUS,
    TRASH,
    DUPLICATE,
    EDIT,
    WIFI_PAIR,
    CHECK,
}

/**
 * Custom 1.5px rounded-stroke vector icons drawn strictly on a normalized 24x24 grid.
 * Uses a reusable [Path] to stay zero-allocation during draw passes.
 */
class GlassIconDrawer {
    private val path = Path()

    fun draw(
        scope: DrawScope,
        icon: GlassIcon,
        cx: Float,
        cy: Float,
        iconSizePx: Float,
        color: Color,
        strokePx: Float = 1.5f * scope.density,
    ) = with(scope) {
        val s = iconSizePx / 24f
        val ox = cx - iconSizePx * 0.5f
        val oy = cy - iconSizePx * 0.5f
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        path.reset()

        fun px(x: Float) = ox + x * s
        fun py(y: Float) = oy + y * s

        when (icon) {
            // Concentric double-ring thumb nub (no crosshair!)
            GlassIcon.STICK_NUB -> {
                drawCircle(color, 7.6f * s, Offset(px(12f), py(12f)), style = stroke)
                drawCircle(color, 3.6f * s, Offset(px(12f), py(12f)), style = stroke)
                drawCircle(color.copy(alpha = color.alpha * 0.65f), 1.1f * s, Offset(px(12f), py(12f)))
            }

            // Crosshair strictly reserved for AIM
            GlassIcon.AIM_RETICLE -> {
                drawCircle(color, 6.2f * s, Offset(px(12f), py(12f)), style = stroke)
                drawLine(color, Offset(px(12f), py(2.5f)), Offset(px(12f), py(6.2f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(12f), py(17.8f)), Offset(px(12f), py(21.5f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(2.5f), py(12f)), Offset(px(6.2f), py(12f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(17.8f), py(12f)), Offset(px(21.5f), py(12f)), strokePx, StrokeCap.Round)
                drawCircle(color, 1.3f * s, Offset(px(12f), py(12f)))
            }

            GlassIcon.DPAD_CROSS -> {
                path.moveTo(px(9.5f), py(4f))
                path.lineTo(px(14.5f), py(4f))
                path.lineTo(px(14.5f), py(9.5f))
                path.lineTo(px(20f), py(9.5f))
                path.lineTo(px(20f), py(14.5f))
                path.lineTo(px(14.5f), py(14.5f))
                path.lineTo(px(14.5f), py(20f))
                path.lineTo(px(9.5f), py(20f))
                path.lineTo(px(9.5f), py(14.5f))
                path.lineTo(px(4f), py(14.5f))
                path.lineTo(px(4f), py(9.5f))
                path.lineTo(px(9.5f), py(9.5f))
                path.close()
                drawPath(path, color, style = stroke)
            }

            // Sleek web-pendulum swing arc for Queens Crimson RT
            GlassIcon.WEB_PENDULUM -> {
                drawCircle(color, 1.6f * s, Offset(px(12f), py(4.5f)))
                drawLine(color, Offset(px(12f), py(6.1f)), Offset(px(16.2f), py(15.2f)), strokePx, StrokeCap.Round)
                drawCircle(color, 2.2f * s, Offset(px(17f), py(16.8f)), style = stroke)
                drawArc(
                    color = color,
                    startAngle = 35f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(px(3.5f), py(2f)),
                    size = Size(17f * s, 18f * s),
                    style = stroke,
                )
            }

            GlassIcon.ATTACK_STRIKE -> {
                path.moveTo(px(5f), py(19f))
                path.lineTo(px(12f), py(11f))
                path.lineTo(px(19f), py(5f))
                path.moveTo(px(9f), py(6f))
                path.lineTo(px(12f), py(11f))
                path.lineTo(px(18f), py(14f))
                path.moveTo(px(15f), py(18.5f))
                path.lineTo(px(12f), py(13.5f))
                drawPath(path, color, style = stroke)
            }

            // Double-chevron pull arc for Queens Crimson ZIP (A)
            GlassIcon.WEB_ZIP_ARC -> {
                drawArc(
                    color = color,
                    startAngle = 195f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(px(4f), py(7f)),
                    size = Size(17f * s, 16f * s),
                    style = stroke,
                )
                path.moveTo(px(11f), py(6.5f))
                path.lineTo(px(15.5f), py(6.5f))
                path.lineTo(px(15.5f), py(11f))
                path.moveTo(px(14.5f), py(4f))
                path.lineTo(px(19.5f), py(4f))
                path.lineTo(px(19.5f), py(9f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.DODGE_CHEVRON -> {
                path.moveTo(px(4.5f), py(16f))
                path.lineTo(px(10f), py(12f))
                path.lineTo(px(4.5f), py(8f))
                path.moveTo(px(12f), py(17f))
                path.lineTo(px(19f), py(12f))
                path.lineTo(px(12f), py(7f))
                drawPath(path, color, style = stroke)
            }

            // Sharp impact chevron for Queens Crimson STRIKE (Y)
            GlassIcon.IMPACT_CHEVRON -> {
                path.moveTo(px(5f), py(14.5f))
                path.lineTo(px(12f), py(5.5f))
                path.lineTo(px(19f), py(14.5f))
                path.moveTo(px(8.5f), py(18.5f))
                path.lineTo(px(12f), py(13.5f))
                path.lineTo(px(15.5f), py(18.5f))
                drawPath(path, color, style = stroke)
                drawLine(color, Offset(px(12f), py(5.5f)), Offset(px(12f), py(11.5f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.GADGET_WHEEL -> {
                drawCircle(color, 7.5f * s, Offset(px(12f), py(12f)), style = stroke)
                drawCircle(color, 2.3f * s, Offset(px(12f), py(12f)), style = stroke)
                drawLine(color, Offset(px(12f), py(4.5f)), Offset(px(12f), py(9.7f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(5.5f), py(15.7f)), Offset(px(10f), py(13.1f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(18.5f), py(15.7f)), Offset(px(14f), py(13.1f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.PERCH -> {
                path.moveTo(px(5f), py(17f))
                path.lineTo(px(19f), py(17f))
                path.moveTo(px(12f), py(5f))
                path.lineTo(px(12f), py(13f))
                path.moveTo(px(8.5f), py(9.5f))
                path.lineTo(px(12f), py(13f))
                path.lineTo(px(15.5f), py(9.5f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.COMBO_FINISHER -> {
                path.moveTo(px(12f), py(3.5f))
                path.lineTo(px(14.5f), py(9.5f))
                path.lineTo(px(20.5f), py(12f))
                path.lineTo(px(14.5f), py(14.5f))
                path.lineTo(px(12f), py(20.5f))
                path.lineTo(px(9.5f), py(14.5f))
                path.lineTo(px(3.5f), py(12f))
                path.lineTo(px(9.5f), py(9.5f))
                path.close()
                drawPath(path, color, style = stroke)
            }

            GlassIcon.COMBO_YANK -> {
                path.moveTo(px(4f), py(12f))
                path.lineTo(px(10f), py(12f))
                path.moveTo(px(7.5f), py(8.5f))
                path.lineTo(px(10.5f), py(12f))
                path.lineTo(px(7.5f), py(15.5f))
                path.moveTo(px(20f), py(12f))
                path.lineTo(px(14f), py(12f))
                path.moveTo(px(16.5f), py(8.5f))
                path.lineTo(px(13.5f), py(12f))
                path.lineTo(px(16.5f), py(15.5f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.COMBO_SUIT -> {
                path.moveTo(px(12f), py(4f))
                path.lineTo(px(18.5f), py(7.8f))
                path.lineTo(px(18.5f), py(16.2f))
                path.lineTo(px(12f), py(20f))
                path.lineTo(px(5.5f), py(16.2f))
                path.lineTo(px(5.5f), py(7.8f))
                path.close()
                drawPath(path, color, style = stroke)
                drawCircle(color, 2.2f * s, Offset(px(12f), py(12f)))
            }

            GlassIcon.SCAN -> {
                drawArc(color, 205f, 130f, false, Offset(px(4.5f), py(6f)), Size(15f * s, 15f * s), style = stroke)
                drawArc(color, 215f, 110f, false, Offset(px(7.5f), py(9.2f)), Size(9f * s, 9f * s), style = stroke)
                drawCircle(color, 1.5f * s, Offset(px(12f), py(15.5f)))
            }

            GlassIcon.HEAL -> {
                drawLine(color, Offset(px(12f), py(5.5f)), Offset(px(12f), py(18.5f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(5.5f), py(12f)), Offset(px(18.5f), py(12f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.CAMERA -> {
                path.moveTo(px(4.5f), py(8.5f))
                path.lineTo(px(4.5f), py(5.5f))
                path.lineTo(px(7.5f), py(5.5f))
                path.moveTo(px(16.5f), py(5.5f))
                path.lineTo(px(19.5f), py(5.5f))
                path.lineTo(px(19.5f), py(8.5f))
                path.moveTo(px(19.5f), py(15.5f))
                path.lineTo(px(19.5f), py(18.5f))
                path.lineTo(px(16.5f), py(18.5f))
                path.moveTo(px(7.5f), py(18.5f))
                path.lineTo(px(4.5f), py(18.5f))
                path.lineTo(px(4.5f), py(15.5f))
                drawPath(path, color, style = stroke)
                drawCircle(color, 2.8f * s, Offset(px(12f), py(12f)), style = stroke)
            }

            GlassIcon.MAP -> {
                path.moveTo(px(4f), py(7f))
                path.lineTo(px(9.5f), py(5f))
                path.lineTo(px(14.5f), py(7.2f))
                path.lineTo(px(20f), py(5f))
                path.lineTo(px(20f), py(17f))
                path.lineTo(px(14.5f), py(19.2f))
                path.lineTo(px(9.5f), py(17f))
                path.lineTo(px(4f), py(19f))
                path.close()
                path.moveTo(px(9.5f), py(5f))
                path.lineTo(px(9.5f), py(17f))
                path.moveTo(px(14.5f), py(7.2f))
                path.lineTo(px(14.5f), py(19.2f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.PAUSE -> {
                drawLine(color, Offset(px(9f), py(6f)), Offset(px(9f), py(18f)), strokePx * 1.15f, StrokeCap.Round)
                drawLine(color, Offset(px(15f), py(6f)), Offset(px(15f), py(18f)), strokePx * 1.15f, StrokeCap.Round)
            }

            GlassIcon.FIRE_TRIGGER -> {
                path.moveTo(px(6f), py(15.5f))
                path.lineTo(px(12f), py(6.5f))
                path.lineTo(px(18f), py(15.5f))
                path.moveTo(px(12f), py(11.5f))
                path.lineTo(px(12f), py(19f))
                drawPath(path, color, style = stroke)
                drawLine(color, Offset(px(7.5f), py(19f)), Offset(px(16.5f), py(19f)), strokePx, StrokeCap.Round)
            }

            // Clean side-profile sedan silhouette for Vinewood CAR (Y)
            GlassIcon.CAR_SEDAN -> {
                path.moveTo(px(3.2f), py(14.6f))
                path.lineTo(px(3.8f), py(11.4f))
                path.lineTo(px(6.8f), py(10.8f))
                path.lineTo(px(9.4f), py(7.4f))
                path.lineTo(px(15.6f), py(7.4f))
                path.lineTo(px(18.2f), py(10.8f))
                path.lineTo(px(20.8f), py(11.6f))
                path.lineTo(px(20.8f), py(14.6f))
                path.close()
                drawPath(path, color, style = stroke)
                drawLine(color, Offset(px(8.4f), py(10.8f)), Offset(px(16.8f), py(10.8f)), strokePx * 0.85f, StrokeCap.Round)
                drawCircle(color, 1.9f * s, Offset(px(7.3f), py(15.8f)), style = stroke)
                drawCircle(color, 1.9f * s, Offset(px(16.7f), py(15.8f)), style = stroke)
            }

            GlassIcon.CAR_EXIT_SEDAN -> {
                path.moveTo(px(3.2f), py(15.6f))
                path.lineTo(px(3.8f), py(12.6f))
                path.lineTo(px(6.6f), py(12f))
                path.lineTo(px(9f), py(9f))
                path.lineTo(px(14.8f), py(9f))
                path.lineTo(px(17f), py(12f))
                path.lineTo(px(19.6f), py(12.8f))
                path.lineTo(px(19.6f), py(15.6f))
                path.close()
                path.moveTo(px(12f), py(6.6f))
                path.lineTo(px(12f), py(3.2f))
                path.moveTo(px(9.6f), py(5.2f))
                path.lineTo(px(12f), py(2.8f))
                path.lineTo(px(14.4f), py(5.2f))
                drawPath(path, color, style = stroke)
                drawCircle(color, 1.7f * s, Offset(px(7f), py(16.6f)), style = stroke)
                drawCircle(color, 1.7f * s, Offset(px(16f), py(16.6f)), style = stroke)
            }

            GlassIcon.STEERING_ARC -> {
                drawCircle(color, 8f * s, Offset(px(12f), py(12f)), style = stroke)
                drawLine(color, Offset(px(4.2f), py(11.5f)), Offset(px(19.8f), py(11.5f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(12f), py(11.5f)), Offset(px(12f), py(19.8f)), strokePx, StrokeCap.Round)
                drawCircle(color, 1.8f * s, Offset(px(12f), py(11.5f)))
            }

            GlassIcon.THROTTLE_BARS -> {
                path.moveTo(px(7f), py(18f))
                path.lineTo(px(12f), py(14f))
                path.lineTo(px(17f), py(18f))
                path.moveTo(px(7f), py(13.5f))
                path.lineTo(px(12f), py(9.5f))
                path.lineTo(px(17f), py(13.5f))
                path.moveTo(px(7f), py(9f))
                path.lineTo(px(12f), py(5f))
                path.lineTo(px(17f), py(9f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.BRAKE_BARS -> {
                drawLine(color, Offset(px(6f), py(7f)), Offset(px(18f), py(7f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(6f), py(12f)), Offset(px(18f), py(12f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(6f), py(17f)), Offset(px(18f), py(17f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.HANDBRAKE -> {
                drawCircle(color, 5.8f * s, Offset(px(12f), py(12f)), style = stroke)
                drawArc(color, 130f, 100f, false, Offset(px(3.2f), py(3.2f)), Size(17.6f * s, 17.6f * s), style = stroke)
                drawArc(color, 310f, 100f, false, Offset(px(3.2f), py(3.2f)), Size(17.6f * s, 17.6f * s), style = stroke)
                drawLine(color, Offset(px(12f), py(8.6f)), Offset(px(12f), py(12.6f)), strokePx, StrokeCap.Round)
                drawCircle(color, 0.9f * s, Offset(px(12f), py(15.2f)))
            }

            GlassIcon.DRIVE_BY -> {
                path.moveTo(px(4f), py(16f))
                path.lineTo(px(16f), py(16f))
                path.lineTo(px(16f), py(7f))
                path.lineTo(px(9f), py(7f))
                path.lineTo(px(4f), py(12f))
                path.close()
                path.moveTo(px(11f), py(11.5f))
                path.lineTo(px(20.5f), py(11.5f))
                path.moveTo(px(18f), py(9f))
                path.lineTo(px(20.5f), py(11.5f))
                path.lineTo(px(18f), py(14f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.HORN -> {
                path.moveTo(px(4f), py(10f))
                path.lineTo(px(8f), py(10f))
                path.lineTo(px(13.5f), py(6.5f))
                path.lineTo(px(13.5f), py(17.5f))
                path.lineTo(px(8f), py(14f))
                path.lineTo(px(4f), py(14f))
                path.close()
                drawPath(path, color, style = stroke)
                drawArc(color, -45f, 90f, false, Offset(px(13.5f), py(8.5f)), Size(6f * s, 7f * s), style = stroke)
                drawArc(color, -50f, 100f, false, Offset(px(15.2f), py(6f)), Size(6.5f * s, 12f * s), style = stroke)
            }

            GlassIcon.SPRINT -> {
                path.moveTo(px(6f), py(16f))
                path.lineTo(px(11f), py(8f))
                path.lineTo(px(16f), py(8f))
                path.moveTo(px(10.5f), py(16f))
                path.lineTo(px(14f), py(12f))
                path.lineTo(px(18.5f), py(12f))
                drawPath(path, color, style = stroke)
                drawLine(color, Offset(px(3.5f), py(12f)), Offset(px(6.5f), py(12f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.JUMP -> {
                path.moveTo(px(5f), py(18f))
                path.quadraticTo(px(12f), py(4f), px(19f), py(18f))
                path.moveTo(px(12f), py(6.5f))
                path.lineTo(px(12f), py(13.5f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.RELOAD -> {
                drawArc(color, 25f, 295f, false, Offset(px(5.2f), py(5.2f)), Size(13.6f * s, 13.6f * s), style = stroke)
                path.moveTo(px(15.5f), py(5.2f))
                path.lineTo(px(18.6f), py(8.2f))
                path.lineTo(px(14.6f), py(9.2f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.COVER -> {
                path.moveTo(px(5f), py(17f))
                path.lineTo(px(19f), py(17f))
                path.moveTo(px(6.5f), py(13f))
                path.lineTo(px(12f), py(7f))
                path.lineTo(px(17.5f), py(13f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.WEAPON_WHEEL -> {
                drawCircle(color, 7.6f * s, Offset(px(12f), py(12f)), style = stroke)
                drawCircle(color, 2f * s, Offset(px(12f), py(12f)), style = stroke)
                drawLine(color, Offset(px(12f), py(4.4f)), Offset(px(12f), py(7.2f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(12f), py(16.8f)), Offset(px(12f), py(19.6f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(4.4f), py(12f)), Offset(px(7.2f), py(12f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(16.8f), py(12f)), Offset(px(19.6f), py(12f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.SPECIAL -> {
                path.moveTo(px(13.5f), py(3.5f))
                path.lineTo(px(6.5f), py(13f))
                path.lineTo(px(12f), py(13f))
                path.lineTo(px(10.5f), py(20.5f))
                path.lineTo(px(17.5f), py(11f))
                path.lineTo(px(12f), py(11f))
                path.close()
                drawPath(path, color, style = stroke)
            }

            GlassIcon.PHONE_MINIMAL -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(px(7f), py(3.5f)),
                    size = Size(10f * s, 17f * s),
                    cornerRadius = CornerRadius(2.4f * s, 2.4f * s),
                    style = stroke,
                )
                drawLine(color, Offset(px(10.5f), py(17.2f)), Offset(px(13.5f), py(17.2f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.GYRO -> {
                drawLine(color, Offset(px(4f), py(14f)), Offset(px(20f), py(10f)), strokePx, StrokeCap.Round)
                drawCircle(color, 2.2f * s, Offset(px(12f), py(12f)), style = stroke)
                drawArc(color, 200f, 95f, false, Offset(px(5.5f), py(5.5f)), Size(13f * s, 13f * s), style = stroke)
                drawArc(color, 20f, 95f, false, Offset(px(5.5f), py(5.5f)), Size(13f * s, 13f * s), style = stroke)
            }

            // Minimal ring emblem for Xbox Series
            GlassIcon.XBOX_RING -> {
                drawCircle(color, 8.2f * s, Offset(px(12f), py(12f)), style = stroke)
                path.moveTo(px(6.8f), py(7.2f))
                path.quadraticTo(px(12f), py(11f), px(17.2f), py(7.2f))
                path.moveTo(px(7.4f), py(16.8f))
                path.quadraticTo(px(12f), py(12.2f), px(16.6f), py(16.8f))
                drawPath(path, color, style = stroke)
            }

            // Minimal DualSense touchpad/shape emblem
            GlassIcon.PS_TOUCHPAD -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(px(3.5f), py(6.5f)),
                    size = Size(17f * s, 11f * s),
                    cornerRadius = CornerRadius(3f * s, 3f * s),
                    style = stroke,
                )
                drawLine(color, Offset(px(7f), py(10f)), Offset(px(17f), py(10f)), strokePx * 0.9f, StrokeCap.Round)
                drawCircle(color, 1.0f * s, Offset(px(8.5f), py(13.8f)))
                drawCircle(color, 1.0f * s, Offset(px(12f), py(13.8f)))
                drawCircle(color, 1.0f * s, Offset(px(15.5f), py(13.8f)))
            }

            GlassIcon.PS_TRIANGLE -> {
                path.moveTo(px(12f), py(5.2f))
                path.lineTo(px(19f), py(17.5f))
                path.lineTo(px(5f), py(17.5f))
                path.close()
                drawPath(path, color, style = stroke)
            }

            GlassIcon.PS_CIRCLE -> {
                drawCircle(color, 6.8f * s, Offset(px(12f), py(12f)), style = stroke)
            }

            GlassIcon.PS_CROSS -> {
                drawLine(color, Offset(px(6.5f), py(6.5f)), Offset(px(17.5f), py(17.5f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(17.5f), py(6.5f)), Offset(px(6.5f), py(17.5f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.PS_SQUARE -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(px(6f), py(6f)),
                    size = Size(12f * s, 12f * s),
                    cornerRadius = CornerRadius(1.2f * s, 1.2f * s),
                    style = stroke,
                )
            }

            GlassIcon.VIEW_PAGES -> {
                drawRoundRect(color, Offset(px(5f), py(7f)), Size(9.5f * s, 7.5f * s), CornerRadius(1.5f * s), style = stroke)
                path.moveTo(px(9.5f), py(17f))
                path.lineTo(px(18.5f), py(17f))
                path.lineTo(px(18.5f), py(10f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.MENU_LINES -> {
                drawLine(color, Offset(px(5.5f), py(7.5f)), Offset(px(18.5f), py(7.5f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(5.5f), py(12f)), Offset(px(18.5f), py(12f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(5.5f), py(16.5f)), Offset(px(18.5f), py(16.5f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.SHOULDER_BAR -> {
                path.moveTo(px(4.5f), py(15.5f))
                path.quadraticTo(px(12f), py(6.5f), px(19.5f), py(15.5f))
                drawPath(path, color, style = stroke)
            }

            // Custom UI icons (zero Material/stock icons)
            GlassIcon.GEAR -> {
                drawCircle(color, 3.6f * s, Offset(px(12f), py(12f)), style = stroke)
                drawCircle(color, 6.8f * s, Offset(px(12f), py(12f)), style = stroke)
                for (i in 0 until 8) {
                    val angle = i * (Math.PI / 4.0)
                    val cos = kotlin.math.cos(angle).toFloat()
                    val sin = kotlin.math.sin(angle).toFloat()
                    drawLine(
                        color = color,
                        start = Offset(px(12f + cos * 6.8f), py(12f + sin * 6.8f)),
                        end = Offset(px(12f + cos * 9.5f), py(12f + sin * 9.5f)),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                }
            }

            GlassIcon.BACK_CHEVRON -> {
                path.moveTo(px(14.8f), py(6f))
                path.lineTo(px(8.8f), py(12f))
                path.lineTo(px(14.8f), py(18f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.PLUS -> {
                drawLine(color, Offset(px(12f), py(5.5f)), Offset(px(12f), py(18.5f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(5.5f), py(12f)), Offset(px(18.5f), py(12f)), strokePx, StrokeCap.Round)
            }

            GlassIcon.TRASH -> {
                drawLine(color, Offset(px(5f), py(7f)), Offset(px(19f), py(7f)), strokePx, StrokeCap.Round)
                path.moveTo(px(9f), py(7f))
                path.lineTo(px(9.8f), py(4.5f))
                path.lineTo(px(14.2f), py(4.5f))
                path.lineTo(px(15f), py(7f))
                path.moveTo(px(7f), py(7f))
                path.lineTo(px(7.8f), py(19f))
                path.lineTo(px(16.2f), py(19f))
                path.lineTo(px(17f), py(7f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.DUPLICATE -> {
                drawRoundRect(color, Offset(px(8.5f), py(8.5f)), Size(10.5f * s, 10.5f * s), CornerRadius(2f * s), style = stroke)
                path.moveTo(px(15.5f), py(8.5f))
                path.lineTo(px(15.5f), py(5.5f))
                path.lineTo(px(5.5f), py(5.5f))
                path.lineTo(px(5.5f), py(15.5f))
                path.lineTo(px(8.5f), py(15.5f))
                drawPath(path, color, style = stroke)
            }

            GlassIcon.EDIT -> {
                path.moveTo(px(5f), py(19f))
                path.lineTo(px(6.5f), py(14f))
                path.lineTo(px(15.5f), py(5f))
                path.lineTo(px(19f), py(8.5f))
                path.lineTo(px(10f), py(17.5f))
                path.close()
                drawPath(path, color, style = stroke)
            }

            GlassIcon.WIFI_PAIR -> {
                drawArc(color, 215f, 110f, false, Offset(px(3.5f), py(6f)), Size(17f * s, 17f * s), style = stroke)
                drawArc(color, 220f, 100f, false, Offset(px(6.8f), py(9.5f)), Size(10.4f * s, 10.4f * s), style = stroke)
                drawCircle(color, 1.5f * s, Offset(px(12f), py(16.8f)))
            }

            GlassIcon.CHECK -> {
                path.moveTo(px(5f), py(12.5f))
                path.lineTo(px(9.8f), py(17.2f))
                path.lineTo(px(19f), py(7.2f))
                drawPath(path, color, style = stroke)
            }
        }
    }
}
