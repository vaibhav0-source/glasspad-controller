package com.glasspad.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasspad.app.data.ControlKind
import com.glasspad.app.data.ControlSpec
import com.glasspad.app.data.ControlStyle
import com.glasspad.app.data.InputFunction
import com.glasspad.app.data.LayoutProfile
import com.glasspad.app.input.ActiveLayout
import com.glasspad.app.input.BezelEdge
import com.glasspad.app.input.GtaMode
import java.util.UUID

private val EDITOR_ICON_CHOICES = listOf(
    GlassIcon.ATTACK_STRIKE,
    GlassIcon.IMPACT_CHEVRON,
    GlassIcon.WEB_ZIP_ARC,
    GlassIcon.WEB_PENDULUM,
    GlassIcon.DODGE_CHEVRON,
    GlassIcon.AIM_RETICLE,
    GlassIcon.FIRE_TRIGGER,
    GlassIcon.STICK_NUB,
    GlassIcon.DPAD_CROSS,
    GlassIcon.CAR_SEDAN,
    GlassIcon.CAR_EXIT_SEDAN,
    GlassIcon.HANDBRAKE,
    GlassIcon.DRIVE_BY,
    GlassIcon.HORN,
    GlassIcon.SPRINT,
    GlassIcon.JUMP,
    GlassIcon.RELOAD,
    GlassIcon.COVER,
    GlassIcon.WEAPON_WHEEL,
    GlassIcon.GADGET_WHEEL,
    GlassIcon.SPECIAL,
    GlassIcon.COMBO_FINISHER,
    GlassIcon.COMBO_YANK,
    GlassIcon.COMBO_SUIT,
    GlassIcon.SCAN,
    GlassIcon.HEAL,
    GlassIcon.CAMERA,
    GlassIcon.MAP,
    GlassIcon.PAUSE,
    GlassIcon.PHONE_MINIMAL,
    GlassIcon.PS_TRIANGLE,
    GlassIcon.PS_CIRCLE,
    GlassIcon.PS_CROSS,
    GlassIcon.PS_SQUARE,
    GlassIcon.SHOULDER_BAR,
    GlassIcon.VIEW_PAGES,
    GlassIcon.MENU_LINES,
)

@Composable
fun LayoutEditorScreen(
    initialCopy: LayoutProfile,
    depth3d: Float,
    onSave: (LayoutProfile) -> Unit,
    onCancel: () -> Unit,
) {
    var draft by remember(initialCopy.id) { mutableStateOf(initialCopy) }
    var editingMode by remember(initialCopy.id) { mutableStateOf(GtaMode.ON_FOOT) }
    var selectedId by remember(initialCopy.id) { mutableStateOf<String?>(initialCopy.controls.firstOrNull()?.id) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showInspector by remember { mutableStateOf(false) }

    val textMeasurer = rememberTextMeasurer()
    val painter = remember(textMeasurer) { GlassPainter(textMeasurer) }
    val density = LocalDensity.current.density
    val activeLayout = remember { ActiveLayout() }

    var canvasW by remember { mutableFloatStateOf(1f) }
    var canvasH by remember { mutableFloatStateOf(1f) }

    val primary = ObsidianTheme.primaryFor(draft.themeKey)
    val secondary = ObsidianTheme.secondaryFor(draft.themeKey)
    val selectedSpec = draft.controls.firstOrNull { it.id == selectedId }

    fun recompute() {
        if (canvasW > 1f && canvasH > 1f) {
            activeLayout.compute(draft, canvasW, canvasH, density)
            activeLayout.rebuildHitOrder(editingMode)
        }
    }

    fun updateControl(id: String, transform: (ControlSpec) -> ControlSpec) {
        draft = draft.copy(
            controls = draft.controls.map { if (it.id == id) transform(it) else it },
        )
    }

    fun addControl(kind: ControlKind) {
        val newId = "ctl_${UUID.randomUUID().toString().take(8)}"
        val modeGroup = if (draft.hasSubModes) (if (editingMode == GtaMode.DRIVING) 2 else 1) else 0
        val newSpec = when (kind) {
            ControlKind.BUTTON -> ControlSpec(
                id = newId,
                kind = ControlKind.BUTTON,
                x = 0.50f, y = 0.50f, w = 0.095f, h = 0.20f,
                label = "BTN",
                icon = GlassIcon.ATTACK_STRIKE,
                bindings = listOf(InputFunction.A_CROSS),
                tone = 0, edge = BezelEdge.RIGHT, style = ControlStyle.KEYCAP,
                modeGroup = modeGroup,
            )
            ControlKind.COMBO -> ControlSpec(
                id = newId,
                kind = ControlKind.COMBO,
                x = 0.50f, y = 0.36f, w = 0.135f, h = 0.145f,
                label = "COMBO",
                subLabel = "A+B",
                icon = GlassIcon.COMBO_FINISHER,
                bindings = listOf(InputFunction.A_CROSS, InputFunction.B_CIRCLE),
                tone = 0, edge = BezelEdge.TOP, style = ControlStyle.PILL,
                modeGroup = modeGroup,
            )
            ControlKind.STICK_LEFT -> ControlSpec(
                id = newId,
                kind = ControlKind.STICK_LEFT,
                x = 0.34f, y = 0.54f, w = 0.19f, h = 0.36f,
                label = "LS",
                icon = GlassIcon.STICK_NUB,
                tone = 0, edge = BezelEdge.LEFT, style = ControlStyle.CIRCLE_CAP,
                floating = false, modeGroup = modeGroup,
            )
            ControlKind.SLIDER_Y -> ControlSpec(
                id = newId,
                kind = ControlKind.SLIDER_Y,
                x = 0.88f, y = 0.55f, w = 0.085f, h = 0.55f,
                label = "RT",
                icon = GlassIcon.THROTTLE_BARS,
                bindings = listOf(InputFunction.RT_R2),
                tone = 1, edge = BezelEdge.RIGHT, style = ControlStyle.SLIDER,
                modeGroup = modeGroup,
            )
            ControlKind.DPAD -> ControlSpec(
                id = newId,
                kind = ControlKind.DPAD,
                x = 0.25f, y = 0.66f, w = 0.165f, h = 0.36f,
                label = "D-PAD",
                icon = GlassIcon.DPAD_CROSS,
                tone = 2, edge = BezelEdge.LEFT, style = ControlStyle.KEYCAP,
                modeGroup = modeGroup,
            )
            else -> return
        }
        draft = draft.copy(controls = draft.controls + newSpec)
        selectedId = newId
        showAddSheet = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianTheme.OledBlack),
    ) {
        // 1. Live Interactive Full-Screen Editor Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged {
                    canvasW = it.width.toFloat().coerceAtLeast(1f)
                    canvasH = it.height.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(draft.controls, editingMode) {
                    detectTapGestures { offset ->
                        activeLayout.compute(draft, size.width.toFloat(), size.height.toFloat(), density)
                        activeLayout.rebuildHitOrder(editingMode)
                        var hit: String? = null
                        for (i in 0 until activeLayout.hitOrderCount) {
                            val z = activeLayout.zones[activeLayout.hitOrder[i]]
                            if (z.contains(offset.x, offset.y)) {
                                hit = z.specId
                                break
                            }
                        }
                        selectedId = hit
                    }
                }
                .pointerInput(selectedId, editingMode, draft.hasSubModes) {
                    detectDragGestures(
                        onDragStart = { start ->
                            activeLayout.compute(draft, size.width.toFloat(), size.height.toFloat(), density)
                            activeLayout.rebuildHitOrder(editingMode)
                            // Allow grabbing any control directly without needing a separate tap first
                            for (i in 0 until activeLayout.hitOrderCount) {
                                val z = activeLayout.zones[activeLayout.hitOrder[i]]
                                if (z.contains(start.x, start.y)) {
                                    selectedId = z.specId
                                    break
                                }
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val id = selectedId ?: return@detectDragGestures
                            val safeW = (activeLayout.safeRight - activeLayout.safeLeft).coerceAtLeast(1f)
                            val contentH = (activeLayout.contentBottom - activeLayout.contentTop).coerceAtLeast(1f)
                            updateControl(id) { spec ->
                                if (spec.inTopBar) {
                                    spec.copy(x = (spec.x + dragAmount.x / safeW).coerceIn(0.14f, 0.86f))
                                } else {
                                    spec.copy(
                                        x = (spec.x + dragAmount.x / safeW).coerceIn(0.04f, 0.96f),
                                        y = (spec.y + dragAmount.y / contentH).coerceIn(0.06f, 0.94f),
                                    )
                                }
                            }
                        },
                    )
                },
        ) {
            recompute()

            // Subtle alignment dot grid
            val step = 26f * density
            var gx = step
            while (gx < size.width) {
                var gy = step
                while (gy < size.height) {
                    drawCircle(Color.White.copy(alpha = 0.04f), 1.1f * density, Offset(gx, gy))
                    gy += step
                }
                gx += step
            }

            // Draw all visible controls in this mode
            for (i in 0 until activeLayout.zoneCount) {
                val z = activeLayout.zones[i]
                if (!activeLayout.isVisibleInMode(z, draft.hasSubModes, editingMode)) continue
                val isSelected = z.specId == selectedId
                val accent = ObsidianTheme.accentForTone(draft.themeKey, z.tone)
                val press = if (isSelected) 0.25f else 0f

                when (z.kind) {
                    ControlKind.BUTTON, ControlKind.COMBO -> {
                        if (z.style == ControlStyle.PILL || z.inTopBar) {
                            painter.drawPill(this, z, accent, press, 0.92f, depth3d)
                        } else {
                            painter.drawActionPad(this, z, accent, press, 0.92f, depth3d)
                        }
                    }
                    ControlKind.SLIDER_Y -> painter.drawVerticalSlider(this, z, accent, 0.35f, press, 0.92f, depth3d)
                    ControlKind.STEER_BAR -> painter.drawSteerBar(
                        this, z, accent, secondary, 0f, false, false,
                        activeLayout.gyroLeft, activeLayout.gyroTop, activeLayout.gyroRight, activeLayout.gyroBottom,
                        0.92f, depth3d,
                    )
                    ControlKind.STICK_LEFT, ControlKind.STICK_RIGHT -> painter.drawStick(this, z, accent, false, z.centerX, z.centerY, z.centerX, z.centerY, 0.92f, depth3d)
                    ControlKind.DPAD -> painter.drawDpad(this, z, accent, 0, press, 0.92f, depth3d)
                    ControlKind.TOUCHPAD -> painter.drawTouchpad(this, z, accent, press, 0.92f, depth3d)
                }

                // Selection highlight frame & corner anchors
                if (isSelected) {
                    val pad = 5f * density
                    drawRoundRect(
                        color = primary.copy(alpha = 0.92f),
                        topLeft = Offset(z.left - pad, z.top - pad),
                        size = androidx.compose.ui.geometry.Size(z.width + pad * 2f, z.height + pad * 2f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f * density),
                        style = Stroke(width = 1.6f * density),
                    )
                    val hR = 3.5f * density
                    drawCircle(primary, hR, Offset(z.left - pad, z.top - pad))
                    drawCircle(primary, hR, Offset(z.right + pad, z.top - pad))
                    drawCircle(primary, hR, Offset(z.left - pad, z.bottom + pad))
                    drawCircle(primary, hR, Offset(z.right + pad, z.bottom + pad))
                }
            }
        }

        // 2. Floating Top Editor Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassPillButton(
                    text = "CANCEL",
                    icon = GlassIcon.BACK_CHEVRON,
                    subtle = true,
                    onClick = onCancel,
                )

                // Editable layout copy name
                Box(
                    modifier = Modifier
                        .width(176.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianTheme.PanelSurface)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    BasicTextField(
                        value = draft.name,
                        onValueChange = { if (it.length <= 28) draft = draft.copy(name = it) },
                        singleLine = true,
                        textStyle = ObsidianTheme.PillStyle.copy(color = ObsidianTheme.TextPrimary, fontSize = 10.sp),
                        cursorBrush = SolidColor(primary),
                    )
                }

                if (draft.hasSubModes) {
                    GlassPillButton(
                        text = if (editingMode == GtaMode.ON_FOOT) "ON FOOT" else "DRIVING",
                        accent = secondary,
                        active = true,
                        onClick = {
                            editingMode = if (editingMode == GtaMode.ON_FOOT) GtaMode.DRIVING else GtaMode.ON_FOOT
                            selectedId = null
                        },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassPillButton(
                    text = "ADD",
                    icon = GlassIcon.PLUS,
                    accent = secondary,
                    onClick = { showAddSheet = true },
                )
                GlassPillButton(
                    text = "SAVE COPY",
                    icon = GlassIcon.CHECK,
                    accent = primary,
                    active = true,
                    onClick = {
                        val cleanName = draft.name.trim().ifEmpty { "Custom Copy" }
                        onSave(draft.copy(name = cleanName, isBuiltIn = false))
                    },
                )
            }
        }

        // 3. Compact Floating Bottom Inspector Bar for Selected Control
        if (selectedSpec != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianTheme.PanelSurface)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = selectedSpec.label.ifEmpty { selectedSpec.kind.name },
                    style = ObsidianTheme.PillStyle.copy(color = primary),
                )

                // Width slider
                Row(modifier = Modifier.width(120.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText("W", style = ObsidianTheme.SubLabelStyle)
                    GlassSlider(
                        value = selectedSpec.w,
                        valueRange = 0.05f..0.42f,
                        accent = primary,
                        onValueChange = { nw -> updateControl(selectedSpec.id) { it.copy(w = nw) } },
                    )
                }

                // Height slider (disabled for fixed top bar pills)
                if (!selectedSpec.inTopBar) {
                    Row(modifier = Modifier.width(120.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BasicText("H", style = ObsidianTheme.SubLabelStyle)
                        GlassSlider(
                            value = selectedSpec.h,
                            valueRange = 0.09f..0.92f,
                            accent = secondary,
                            onValueChange = { nh -> updateControl(selectedSpec.id) { it.copy(h = nh) } },
                        )
                    }
                }

                GlassPillButton(
                    text = "EDIT",
                    icon = GlassIcon.EDIT,
                    accent = secondary,
                    onClick = { showInspector = true },
                )

                GlassPillButton(
                    text = "REMOVE",
                    icon = GlassIcon.TRASH,
                    accent = ObsidianTheme.BrakeHint,
                    subtle = true,
                    onClick = {
                        draft = draft.copy(controls = draft.controls.filterNot { it.id == selectedSpec.id })
                        selectedId = null
                    },
                )
            }
        }

        // 4. Add Control Picker Sheet
        if (showAddSheet) {
            AddControlSheet(
                accent = secondary,
                onPick = { addControl(it) },
                onClose = { showAddSheet = false },
            )
        }

        // 5. Edit Control Function / Label / Icon Sheet
        if (showInspector && selectedSpec != null) {
            ControlInspectorSheet(
                spec = selectedSpec,
                accent = primary,
                secondary = secondary,
                onUpdate = { updated ->
                    updateControl(selectedSpec.id) { updated }
                },
                onClose = { showInspector = false },
            )
        }
    }
}

@Composable
private fun AddControlSheet(
    accent: Color,
    onPick: (ControlKind) -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(20.dp)
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(shape)
                .background(ObsidianTheme.PanelSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText("ADD CONTROL", style = ObsidianTheme.CardTitleStyle)
                GlassPillButton(text = "CLOSE", subtle = true, onClick = onClose)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                GlassPillButton(text = "BUTTON", icon = GlassIcon.ATTACK_STRIKE, accent = accent, onClick = { onPick(ControlKind.BUTTON) })
                GlassPillButton(text = "COMBO PILL", icon = GlassIcon.COMBO_FINISHER, accent = accent, onClick = { onPick(ControlKind.COMBO) })
                GlassPillButton(text = "STICK", icon = GlassIcon.STICK_NUB, accent = accent, onClick = { onPick(ControlKind.STICK_LEFT) })
                GlassPillButton(text = "SLIDER", icon = GlassIcon.THROTTLE_BARS, accent = accent, onClick = { onPick(ControlKind.SLIDER_Y) })
                GlassPillButton(text = "D-PAD", icon = GlassIcon.DPAD_CROSS, accent = accent, onClick = { onPick(ControlKind.DPAD) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlInspectorSheet(
    spec: ControlSpec,
    accent: Color,
    secondary: Color,
    onUpdate: (ControlSpec) -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            modifier = Modifier
                .width(560.dp)
                .height(310.dp)
                .clip(shape)
                .background(ObsidianTheme.PanelSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText("EDIT CONTROL", style = ObsidianTheme.CardTitleStyle)
                GlassPillButton(text = "DONE", accent = accent, active = true, onClick = onClose)
            }

            // Label editor
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText("LABEL", style = ObsidianTheme.SubLabelStyle)
                Box(
                    modifier = Modifier
                        .width(180.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    BasicTextField(
                        value = spec.label,
                        onValueChange = { if (it.length <= 12) onUpdate(spec.copy(label = it.uppercase())) },
                        singleLine = true,
                        textStyle = ObsidianTheme.PillStyle.copy(color = ObsidianTheme.TextPrimary),
                        cursorBrush = SolidColor(accent),
                    )
                }
                BasicText("STYLE", style = ObsidianTheme.SubLabelStyle)
                GlassPillButton(
                    text = if (spec.style == ControlStyle.PILL) "PILL" else "KEYCAP",
                    subtle = true,
                    onClick = {
                        val next = if (spec.style == ControlStyle.PILL) ControlStyle.KEYCAP else ControlStyle.PILL
                        onUpdate(spec.copy(style = next))
                    },
                )
            }

            // Bound Functions multi-select (supports single input OR custom combo like A+B / LB+RB!)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val activeSub = if (spec.bindings.isEmpty()) "NONE" else spec.bindings.joinToString("+") { it.shortLabel }
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    BasicText("BOUND FUNCTIONS (MULTI-SELECT)", style = ObsidianTheme.SubLabelStyle)
                    BasicText(activeSub, style = ObsidianTheme.TelemetryStyle.copy(color = secondary))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    InputFunction.entries.forEach { fn ->
                        val selected = fn in spec.bindings
                        GlassPillButton(
                            text = fn.label,
                            accent = secondary,
                            active = selected,
                            subtle = !selected,
                            onClick = {
                                val nextBindings = if (selected) {
                                    spec.bindings - fn
                                } else {
                                    spec.bindings + fn
                                }
                                val nextSub = if (nextBindings.size > 1) {
                                    nextBindings.joinToString("+") { it.shortLabel }
                                } else if (nextBindings.size == 1 && spec.subLabel.contains("+")) {
                                    ""
                                } else {
                                    spec.subLabel
                                }
                                onUpdate(spec.copy(bindings = nextBindings, subLabel = nextSub))
                            },
                        )
                    }
                }
            }

            // Custom vector icon picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText("CUSTOM ICON", style = ObsidianTheme.SubLabelStyle)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EDITOR_ICON_CHOICES.forEach { icon ->
                        val isPicked = spec.icon == icon
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isPicked) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f))
                                .border(1.dp, if (isPicked) accent else Color.White.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onUpdate(spec.copy(icon = icon)) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlassVectorIcon(icon, if (isPicked) accent else ObsidianTheme.TextMuted, size = 16.dp)
                        }
                    }
                }
            }
        }
    }
}
