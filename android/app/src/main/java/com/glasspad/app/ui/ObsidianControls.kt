package com.glasspad.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Reusable Obsidian Glass Compose UI primitives (zero Material widgets or stock icons).
 */
@Composable
fun GlassVectorIcon(
    icon: GlassIcon,
    color: Color = ObsidianTheme.TextPrimary,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    val drawer = remember { GlassIconDrawer() }
    Canvas(modifier = modifier.size(size)) {
        drawer.draw(
            scope = this,
            icon = icon,
            cx = this.size.width * 0.5f,
            cy = this.size.height * 0.5f,
            iconSizePx = minOf(this.size.width, this.size.height),
            color = color,
        )
    }
}

@Composable
fun GlassPillButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: GlassIcon? = null,
    accent: Color = ObsidianTheme.CrimsonSecondary,
    active: Boolean = false,
    subtle: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val bg = when {
        active -> Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.14f)))
        subtle -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.045f), Color.White.copy(alpha = 0.02f)))
        else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.035f)))
    }
    val borderColor = if (active) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = if (subtle) 0.08f else 0.14f)
    val fg = if (active) ObsidianTheme.TextPrimary else ObsidianTheme.TextPrimary.copy(alpha = if (subtle) 0.74f else 0.90f)

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            GlassVectorIcon(
                icon = icon,
                color = if (active) accent else fg,
                size = 14.dp,
            )
            if (text.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
            }
        }
        if (text.isNotEmpty()) {
            BasicText(
                text = text,
                style = ObsidianTheme.PillStyle.copy(color = fg),
            )
        }
    }
}

@Composable
fun GlassSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accent: Color = ObsidianTheme.CrimsonSecondary,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val cy = size.height * 0.5f
            val pad = 8.dp.toPx()
            val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
            val trackH = 4.dp.toPx()

            // Recessed track
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = Offset(pad, cy - trackH * 0.5f),
                size = Size(trackW, trackH),
                cornerRadius = CornerRadius(trackH * 0.5f),
            )
            // Active fill
            val fillW = trackW * norm
            if (fillW > 1f) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.85f),
                    topLeft = Offset(pad, cy - trackH * 0.5f),
                    size = Size(fillW, trackH),
                    cornerRadius = CornerRadius(trackH * 0.5f),
                )
            }
            // Projected knob cap
            val kx = pad + fillW
            drawCircle(Color.Black.copy(alpha = 0.55f), 8.5.dp.toPx(), Offset(kx, cy + 1.5.dp.toPx()))
            drawCircle(Color(0xFF1F2430), 7.5.dp.toPx(), Offset(kx, cy))
            drawCircle(accent, 7.5.dp.toPx(), Offset(kx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx()))
        }
    }
}
