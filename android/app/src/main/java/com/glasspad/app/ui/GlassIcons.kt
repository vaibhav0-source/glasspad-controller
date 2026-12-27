package com.glasspad.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

enum class GlassIcon {
    WEB_SWING_ARC,
    AIM_RETICLE,
    ATTACK_STRIKE,
    WEB_ZIP,
    DODGE_CHEVRON,
    WEB_STRIKE,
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
    STEERING_ARC,
    THROTTLE_BARS,
    BRAKE_BARS,
    HANDBRAKE,
    DRIVE_BY,
    HORN,
    CAR_ENTER,
    CAR_EXIT,
    SPRINT,
    JUMP,
    RELOAD,
    COVER,
    WEAPON_WHEEL,
    SPECIAL,
    GYRO,
    LOOK,
}

/**
 * Custom 1.5px rounded-stroke vector icons drawn strictly on a normalized 24x24 grid.
 * Uses a reusable [Path] and [Stroke] to stay zero-allocation during draw passes.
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
            GlassIcon.WEB_SWING_ARC -> {
                path.moveTo(px(4f), py(19f))
                path.quadraticTo(px(9f), py(4f), px(20f), py(7f))
                drawPath(path, color, style = stroke)
                drawLine(color, Offset(px(12f), py(7.8f)), Offset(px(12f), py(19.5f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(8.5f), py(12.2f)), Offset(px(15.5f), py(14.6f)), strokePx, StrokeCap.Round)
                drawCircle(color, 1.8f * s, Offset(px(12f), py(7.5f)), style = stroke)
            }

            GlassIcon.AIM_RETICLE -> {
                drawCircle(color, 6.2f * s, Offset(px(12f), py(12f)), style = stroke)
                drawLine(color, Offset(px(12f), py(2.5f)), Offset(px(12f), py(6.2f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(12f), py(17.8f)), Offset(px(12f), py(21.5f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(2.5f), py(12f)), Offset(px(6.2f), py(12f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(17.8f), py(12f)), Offset(px(21.5f), py(12f)), strokePx, StrokeCap.Round)
                drawCircle(color, 1.4f * s, Offset(px(12f), py(12f)))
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

            GlassIcon.WEB_ZIP -> {
                path.moveTo(px(5f), py(18f))
                path.quadraticTo(px(10f), py(12f), px(18f), py(6f))
                path.moveTo(px(12.5f), py(6f))
                path.lineTo(px(18f), py(6f))
                path.lineTo(px(18f), py(11.5f))
                drawPath(path, color, style = stroke)
                drawCircle(color, 1.6f * s, Offset(px(5f), py(18f)))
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

            GlassIcon.WEB_STRIKE -> {
                path.moveTo(px(4f), py(18f))
                path.lineTo(px(18.5f), py(6f))
                path.moveTo(px(14f), py(5.5f))
                path.lineTo(px(19f), py(5.5f))
                path.lineTo(px(19f), py(10.5f))
                drawPath(path, color, style = stroke)
                drawArc(
                    color = color,
                    startAngle = 195f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(px(6f), py(6f)),
                    size = Size(12f * s, 12f * s),
                    style = stroke,
                )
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

            GlassIcon.CAR_ENTER -> {
                path.moveTo(px(4f), py(14f))
                path.lineTo(px(6f), py(9f))
                path.lineTo(px(15f), py(9f))
                path.lineTo(px(17.5f), py(14f))
                path.lineTo(px(4f), py(14f))
                path.moveTo(px(14f), py(5.5f))
                path.lineTo(px(19.5f), py(5.5f))
                path.moveTo(px(17f), py(3.5f))
                path.lineTo(px(19.5f), py(5.5f))
                path.lineTo(px(17f), py(7.5f))
                drawPath(path, color, style = stroke)
                drawCircle(color, 1.8f * s, Offset(px(7.2f), py(16.2f)), style = stroke)
                drawCircle(color, 1.8f * s, Offset(px(14.5f), py(16.2f)), style = stroke)
            }

            GlassIcon.CAR_EXIT -> {
                path.moveTo(px(4f), py(14.5f))
                path.lineTo(px(6f), py(9.5f))
                path.lineTo(px(14.5f), py(9.5f))
                path.lineTo(px(16.8f), py(14.5f))
                path.lineTo(px(4f), py(14.5f))
                path.moveTo(px(19.5f), py(6f))
                path.lineTo(px(14.5f), py(6f))
                path.moveTo(px(16.8f), py(3.8f))
                path.lineTo(px(14.5f), py(6f))
                path.lineTo(px(16.8f), py(8.2f))
                drawPath(path, color, style = stroke)
                drawCircle(color, 1.8f * s, Offset(px(7.2f), py(16.7f)), style = stroke)
                drawCircle(color, 1.8f * s, Offset(px(13.8f), py(16.7f)), style = stroke)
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

            GlassIcon.GYRO -> {
                drawLine(color, Offset(px(4f), py(14f)), Offset(px(20f), py(10f)), strokePx, StrokeCap.Round)
                drawCircle(color, 2.2f * s, Offset(px(12f), py(12f)), style = stroke)
                drawArc(color, 200f, 95f, false, Offset(px(5.5f), py(5.5f)), Size(13f * s, 13f * s), style = stroke)
                drawArc(color, 20f, 95f, false, Offset(px(5.5f), py(5.5f)), Size(13f * s, 13f * s), style = stroke)
            }

            GlassIcon.LOOK -> {
                drawCircle(color, 6f * s, Offset(px(12f), py(12f)), style = stroke)
                drawCircle(color, 1.3f * s, Offset(px(12f), py(12f)))
                drawLine(color, Offset(px(12f), py(3.5f)), Offset(px(12f), py(6f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(12f), py(18f)), Offset(px(12f), py(20.5f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(3.5f), py(12f)), Offset(px(6f), py(12f)), strokePx, StrokeCap.Round)
                drawLine(color, Offset(px(18f), py(12f)), Offset(px(20.5f), py(12f)), strokePx, StrokeCap.Round)
            }
        }
    }
}
