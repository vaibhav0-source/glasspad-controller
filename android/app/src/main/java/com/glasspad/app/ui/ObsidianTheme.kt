package com.glasspad.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.glasspad.app.data.ThemeKey

object ObsidianTheme {
    // Pure OLED canvas & physical keycap glass surfaces
    val OledBlack = Color(0xFF0A0B0E)
    val SocketFill = Color(0xFF050608)
    val SocketRim = Color(0x14FFFFFF)
    val CapTop = Color(0x1FFFFFFF)             // Subtle vertical top lighting
    val CapBottom = Color(0x0AFFFFFF)          // Subtle vertical lower shading
    val CapSkirt = Color(0xFF14171F)           // 3D physical lower bevel thickness
    val GlassFill = Color(0x0FFFFFFF)          // rgba(255, 255, 255, 0.06)
    val GlassBorder = Color(0x1CFFFFFF)
    val SpecularTop = Color(0x70FFFFFF)
    val TextPrimary = Color(0xFFF2F4F8)
    val TextMuted = Color(0x90E5E7EB)
    val BadgeAlpha25 = Color(0x40FFFFFF)       // 25% opacity A/B/X/Y prompt badge
    val BrakeHint = Color(0xFFF43F5E)
    val PanelSurface = Color(0xF00E1015)

    // Profile palettes
    val CrimsonPrimary = Color(0xFFE11D48)     // Queens Crimson (Spider-Man)
    val CrimsonSecondary = Color(0xFF38BDF8)

    val VinewoodPrimary = Color(0xFFF59E0B)    // Vinewood Dusk (GTA V)
    val VinewoodSecondary = Color(0xFF22C55E)

    val XboxPrimary = Color(0xFF22C55E)        // Emerald Graphite (Xbox Series)
    val XboxSecondary = Color(0xFF38BDF8)

    val DualSensePrimary = Color(0xFF38BDF8)   // DualSense Ice (PS5)
    val DualSenseSecondary = Color(0xFF818CF8)

    fun primaryFor(key: ThemeKey): Color = when (key) {
        ThemeKey.CRIMSON -> CrimsonPrimary
        ThemeKey.VINEWOOD -> VinewoodPrimary
        ThemeKey.XBOX -> XboxPrimary
        ThemeKey.DUALSENSE -> DualSensePrimary
    }

    fun secondaryFor(key: ThemeKey): Color = when (key) {
        ThemeKey.CRIMSON -> CrimsonSecondary
        ThemeKey.VINEWOOD -> VinewoodSecondary
        ThemeKey.XBOX -> XboxSecondary
        ThemeKey.DUALSENSE -> DualSenseSecondary
    }

    fun accentForTone(key: ThemeKey, tone: Int): Color = when (tone) {
        1 -> secondaryFor(key)
        2 -> Color.White
        3 -> BrakeHint
        else -> primaryFor(key)
    }

    val WordmarkStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        letterSpacing = 1.6.sp,
        color = TextPrimary,
    )

    val CardTitleStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.4.sp,
        color = TextPrimary,
    )

    val LabelStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        letterSpacing = 0.9.sp,
        color = TextPrimary,
    )

    val SubLabelStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 8.sp,
        letterSpacing = 0.7.sp,
        color = TextMuted,
    )

    val PillStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.sp,
        letterSpacing = 0.95.sp,
        color = TextPrimary,
    )

    val BadgeStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 8.5.sp,
        letterSpacing = 0.4.sp,
        color = BadgeAlpha25,
    )

    val TelemetryStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        letterSpacing = 0.6.sp,
        color = TextMuted,
    )
}
