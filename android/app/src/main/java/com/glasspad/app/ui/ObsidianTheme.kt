package com.glasspad.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.glasspad.app.input.GameProfile

object ObsidianTheme {
    // Pure OLED canvas & frosted glass surfaces
    val OledBlack = Color(0xFF0A0B0E)
    val GlassFill = Color(0x0FFFFFFF)           // rgba(255, 255, 255, 0.06)
    val GlassFillElevated = Color(0x14FFFFFF)   // rgba(255, 255, 255, 0.08)
    val GlassBorder = Color(0x1AFFFFFF)         // rgba(255, 255, 255, 0.10)
    val SpecularTop = Color(0x52FFFFFF)         // Crisp 1px top hairline specular
    val TextPrimary = Color(0xFFF2F4F8)
    val TextMuted = Color(0x88E5E7EB)
    val BadgeAlpha25 = Color(0x40FFFFFF)        // Exact 25% opacity A/B/X/Y prompt badge
    val BrakeHint = Color(0xFFF43F5E)

    // Profile palettes
    val CrimsonPrimary = Color(0xFFE11D48)      // Queens Crimson
    val CrimsonSecondary = Color(0xFF38BDF8)

    val VinewoodPrimary = Color(0xFFF59E0B)     // Vinewood Dusk
    val VinewoodSecondary = Color(0xFF22C55E)

    fun primaryFor(profile: GameProfile): Color = when (profile) {
        GameProfile.QUEENS_CRIMSON -> CrimsonPrimary
        GameProfile.VINEWOOD_DUSK -> VinewoodPrimary
    }

    fun secondaryFor(profile: GameProfile): Color = when (profile) {
        GameProfile.QUEENS_CRIMSON -> CrimsonSecondary
        GameProfile.VINEWOOD_DUSK -> VinewoodSecondary
    }

    val LabelStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 1.1.sp,
        color = TextPrimary,
    )

    val SubLabelStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 8.5.sp,
        letterSpacing = 0.8.sp,
        color = TextMuted,
    )

    val PillStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.5.sp,
        letterSpacing = 1.0.sp,
        color = TextPrimary,
    )

    val BadgeStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.sp,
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
