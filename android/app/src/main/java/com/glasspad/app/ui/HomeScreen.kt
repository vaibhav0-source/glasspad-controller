package com.glasspad.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasspad.app.data.AppSettings
import com.glasspad.app.data.ControllerProtocol
import com.glasspad.app.data.LayoutProfile

@Composable
fun HomeScreen(
    builtInProfiles: List<LayoutProfile>,
    customCopies: List<LayoutProfile>,
    settings: AppSettings,
    onPlay: (LayoutProfile) -> Unit,
    onCustomizeAsCopy: (LayoutProfile) -> Unit,
    onDuplicateCopy: (LayoutProfile) -> Unit,
    onDeleteCopy: (LayoutProfile) -> Unit,
    onSettingsChange: (AppSettings) -> Unit,
) {
    var showSettings by remember { mutableStateOf(false) }
    var showPairModal by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianTheme.OledBlack),
    ) {
        // Subtle ambient OLED top horizon glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x1838BDF8), Color.Transparent),
                    center = Offset(size.width * 0.5f, -size.height * 0.25f),
                    radius = size.width * 0.65f,
                ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 1. Top Bar: GlassPad wordmark left; DEMO pill + custom Gear icon right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f))))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .border(1.5.dp, ObsidianTheme.CrimsonSecondary, RoundedCornerShape(3.dp)),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    BasicText(text = "GlassPad", style = ObsidianTheme.WordmarkStyle)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Compact DEMO status pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ObsidianTheme.XboxPrimary),
                        )
                        Spacer(Modifier.width(6.dp))
                        BasicText(text = "DEMO", style = ObsidianTheme.PillStyle)
                    }

                    // Custom Gear Settings button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(11.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showSettings = true },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassVectorIcon(GlassIcon.GEAR, ObsidianTheme.TextPrimary.copy(alpha = 0.9f), size = 17.dp)
                    }
                }
            }

            // 2. Horizontal scrollable row of frosted 3D squircle layout cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                builtInProfiles.forEach { profile ->
                    LayoutCard(
                        profile = profile,
                        depth3d = settings.depth3d,
                        onPlay = { onPlay(profile) },
                        onCustomize = { onCustomizeAsCopy(profile) },
                        onDuplicate = null,
                        onDelete = null,
                    )
                }
                customCopies.forEach { copy ->
                    LayoutCard(
                        profile = copy,
                        depth3d = settings.depth3d,
                        onPlay = { onPlay(copy) },
                        onCustomize = { onCustomizeAsCopy(copy) },
                        onDuplicate = { onDuplicateCopy(copy) },
                        onDelete = { onDeleteCopy(copy) },
                    )
                }
            }

            // 3. Bottom Quick-Options Dock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.03f))))
                        .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassPillButton(
                        text = "PAIR PC",
                        icon = GlassIcon.WIFI_PAIR,
                        accent = ObsidianTheme.DualSensePrimary,
                        onClick = { showPairModal = true },
                    )
                    GlassPillButton(
                        text = if (settings.protocol == ControllerProtocol.XBOX_XINPUT) "MODE: XINPUT" else "MODE: DS4 GYRO",
                        accent = if (settings.protocol == ControllerProtocol.XBOX_XINPUT) ObsidianTheme.XboxPrimary else ObsidianTheme.DualSensePrimary,
                        active = true,
                        onClick = {
                            val next = if (settings.protocol == ControllerProtocol.XBOX_XINPUT) {
                                ControllerProtocol.DS4_GYRO
                            } else {
                                ControllerProtocol.XBOX_XINPUT
                            }
                            onSettingsChange(settings.copy(protocol = next))
                        },
                    )
                    GlassPillButton(
                        text = if (settings.hapticsEnabled) "HAPTICS ON" else "HAPTICS OFF",
                        accent = ObsidianTheme.VinewoodPrimary,
                        active = settings.hapticsEnabled,
                        subtle = !settings.hapticsEnabled,
                        onClick = { onSettingsChange(settings.copy(hapticsEnabled = !settings.hapticsEnabled)) },
                    )
                    GlassPillButton(
                        text = if (settings.volBumpersEnabled) "VOL LB/RB ON" else "VOL LB/RB OFF",
                        accent = ObsidianTheme.CrimsonSecondary,
                        active = settings.volBumpersEnabled,
                        subtle = !settings.volBumpersEnabled,
                        onClick = { onSettingsChange(settings.copy(volBumpersEnabled = !settings.volBumpersEnabled)) },
                    )
                }
            }
        }

        // Settings modal sheet
        if (showSettings) {
            SettingsSheet(
                settings = settings,
                onChange = onSettingsChange,
                onClose = { showSettings = false },
            )
        }

        // Pair PC placeholder modal
        if (showPairModal) {
            PairPcModal(
                onClose = { showPairModal = false },
            )
        }
    }
}

@Composable
private fun LayoutCard(
    profile: LayoutProfile,
    depth3d: Float,
    onPlay: () -> Unit,
    onCustomize: () -> Unit,
    onDuplicate: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val accent = ObsidianTheme.primaryFor(profile.themeKey)
    val secondary = ObsidianTheme.secondaryFor(profile.themeKey)
    val cardShape = RoundedCornerShape(22.dp)
    val skirtOffset = (3f * depth3d).dp

    Box(
        modifier = Modifier
            .width(196.dp)
            .height(186.dp)
            .padding(bottom = skirtOffset),
    ) {
        // 3D physical lower skirt
        if (depth3d > 0.08f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = skirtOffset)
                    .clip(cardShape)
                    .background(ObsidianTheme.CapSkirt),
            )
        }

        // Raised card surface
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.085f),
                            Color.White.copy(alpha = 0.035f),
                        ),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.14f), cardShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onPlay,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Card top row: emblem + COPY badge / actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassVectorIcon(profile.emblemIcon, accent, size = 22.dp)
                }

                if (!profile.isBuiltIn) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(secondary.copy(alpha = 0.16f))
                                .border(1.dp, secondary.copy(alpha = 0.40f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            BasicText("COPY", style = ObsidianTheme.BadgeStyle.copy(color = secondary, fontSize = 7.5.sp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (onDuplicate != null) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color.White.copy(alpha = 0.07f))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onDuplicate,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    GlassVectorIcon(GlassIcon.DUPLICATE, ObsidianTheme.TextMuted, size = 12.dp)
                                }
                            }
                            if (onDelete != null) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(ObsidianTheme.BrakeHint.copy(alpha = 0.12f))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onDelete,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    GlassVectorIcon(GlassIcon.TRASH, ObsidianTheme.BrakeHint, size = 12.dp)
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.9f)),
                    )
                }
            }

            // Title & subtitle
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(text = profile.name, style = ObsidianTheme.CardTitleStyle)
                BasicText(
                    text = profile.subtitle,
                    style = ObsidianTheme.SubLabelStyle.copy(color = ObsidianTheme.TextMuted.copy(alpha = 0.72f), fontSize = 9.5.sp),
                )
            }

            // Actions: Tap card plays, compact Customize pill clones as new copy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "PLAY",
                    style = ObsidianTheme.PillStyle.copy(color = accent, fontSize = 9.sp),
                )
                GlassPillButton(
                    text = "CUSTOMIZE",
                    icon = GlassIcon.EDIT,
                    accent = accent,
                    subtle = true,
                    onClick = onCustomize,
                )
            }
        }
    }
}

@Composable
private fun SettingsSheet(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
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
                .width(460.dp)
                .clip(shape)
                .background(ObsidianTheme.PanelSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassVectorIcon(GlassIcon.GEAR, ObsidianTheme.DualSensePrimary, size = 16.dp)
                    BasicText("SETTINGS", style = ObsidianTheme.CardTitleStyle)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillButton(
                        text = "RESET",
                        subtle = true,
                        onClick = { onChange(AppSettings()) },
                    )
                    GlassPillButton(
                        text = "DONE",
                        accent = ObsidianTheme.DualSensePrimary,
                        active = true,
                        onClick = onClose,
                    )
                }
            }

            SettingSliderRow(
                label = "Stick Deadzone",
                valueText = "${(settings.stickDeadzone * 100).toInt()}%",
                value = settings.stickDeadzone,
                range = 0.02f..0.35f,
                accent = ObsidianTheme.CrimsonSecondary,
                onChange = { onChange(settings.copy(stickDeadzone = it)) },
            )
            SettingSliderRow(
                label = "Response Curve",
                valueText = String.format("%.2fx", settings.curveExponent),
                value = settings.curveExponent,
                range = 1.0f..2.8f,
                accent = ObsidianTheme.VinewoodPrimary,
                onChange = { onChange(settings.copy(curveExponent = it)) },
            )
            SettingSliderRow(
                label = "Bezel Glow Intensity",
                valueText = "${(settings.bezelGlowIntensity * 100).toInt()}%",
                value = settings.bezelGlowIntensity,
                range = 0.0f..1.0f,
                accent = ObsidianTheme.CrimsonPrimary,
                onChange = { onChange(settings.copy(bezelGlowIntensity = it)) },
            )
            SettingSliderRow(
                label = "3D Button Depth",
                valueText = if (settings.depth3d < 0.08f) "FLAT" else "${(settings.depth3d * 100).toInt()}%",
                value = settings.depth3d,
                range = 0.0f..1.0f,
                accent = ObsidianTheme.XboxPrimary,
                onChange = { onChange(settings.copy(depth3d = it)) },
            )
        }
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(label, style = ObsidianTheme.LabelStyle)
            BasicText(valueText, style = ObsidianTheme.TelemetryStyle.copy(color = accent))
        }
        GlassSlider(value = value, valueRange = range, onValueChange = onChange, accent = accent)
    }
}

@Composable
private fun PairPcModal(onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.70f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(22.dp)
        Row(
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
                .padding(22.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Minimalist geometric QR placeholder frame
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, ObsidianTheme.DualSensePrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                GlassVectorIcon(GlassIcon.WIFI_PAIR, ObsidianTheme.DualSensePrimary, size = 34.dp)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText("PAIR WINDOWS PC", style = ObsidianTheme.CardTitleStyle)
                BasicText(
                    text = "Local Wi-Fi pairing via QR code or direct IP arrives with the GlassPad Windows server. Offline DEMO mode is active for testing all layouts.",
                    style = ObsidianTheme.SubLabelStyle.copy(fontSize = 10.sp, lineHeight = 14.sp),
                )
                Spacer(Modifier.height(2.dp))
                GlassPillButton(
                    text = "CLOSE",
                    accent = ObsidianTheme.DualSensePrimary,
                    active = true,
                    onClick = onClose,
                )
            }
        }
    }
}
