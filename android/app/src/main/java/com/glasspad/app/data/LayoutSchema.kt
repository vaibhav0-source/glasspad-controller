package com.glasspad.app.data

import com.glasspad.app.input.BezelEdge
import com.glasspad.app.input.Buttons
import com.glasspad.app.ui.GlassIcon
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeKey {
    CRIMSON,
    VINEWOOD,
    XBOX,
    DUALSENSE,
}

enum class ControlKind {
    BUTTON,
    COMBO,
    STICK_LEFT,
    STICK_RIGHT,
    SLIDER_Y,
    STEER_BAR,
    DPAD,
    TOUCHPAD,
}

enum class ControlStyle {
    KEYCAP,
    PILL,
    SLIDER,
    CIRCLE_CAP,
}

/**
 * All bindable controller inputs supported across Xbox, PS5 DualSense, and custom combo pills.
 */
enum class InputFunction(
    val bit: Int,
    val label: String,
    val shortLabel: String,
    val isAnalogTrigger: Boolean = false,
) {
    A_CROSS(Buttons.A, "A / Cross", "A"),
    B_CIRCLE(Buttons.B, "B / Circle", "B"),
    X_SQUARE(Buttons.X, "X / Square", "X"),
    Y_TRIANGLE(Buttons.Y, "Y / Triangle", "Y"),
    LB_L1(Buttons.LB, "LB / L1", "LB"),
    RB_R1(Buttons.RB, "RB / R1", "RB"),
    LT_L2(Buttons.LT_DIGITAL, "LT / L2", "LT", isAnalogTrigger = true),
    RT_R2(Buttons.RT_DIGITAL, "RT / R2", "RT", isAnalogTrigger = true),
    L3(Buttons.L3, "L3", "L3"),
    R3(Buttons.R3, "R3", "R3"),
    DPAD_UP(Buttons.DPAD_UP, "D-Up", "UP"),
    DPAD_DOWN(Buttons.DPAD_DOWN, "D-Down", "DN"),
    DPAD_LEFT(Buttons.DPAD_LEFT, "D-Left", "LF"),
    DPAD_RIGHT(Buttons.DPAD_RIGHT, "D-Right", "RT"),
    VIEW_CREATE(Buttons.VIEW, "View / Create", "VIEW"),
    MENU_OPTIONS(Buttons.MENU, "Menu / Options", "MENU"),
    TOUCHPAD(Buttons.TOUCHPAD, "Touchpad", "PAD"),
}

data class ControlSpec(
    val id: String,
    val kind: ControlKind,
    val x: Float,                 // Normalized center X [0..1] in safe area
    val y: Float,                 // Normalized center Y [0..1] in safe area (or top strip band)
    val w: Float,                 // Normalized width [0..1]
    val h: Float,                 // Normalized height [0..1]
    val label: String = "",
    val subLabel: String = "",
    val badge: String = "",       // Tiny 25%-opacity TV prompt corner badge (e.g. A/B/X/Y)
    val icon: GlassIcon? = null,
    val bindings: List<InputFunction> = emptyList(),
    val tone: Int = 0,            // 0 = primary, 1 = secondary, 2 = neutral, 3 = brake rose
    val edge: Int = BezelEdge.RIGHT,
    val style: ControlStyle = ControlStyle.KEYCAP,
    val floating: Boolean = false,
    val cruiseNotch: Boolean = false,
    val compact: Boolean = false,
    val inTopBar: Boolean = false,
    val modeGroup: Int = 0,       // 0 = always, 1 = GTA On Foot, 2 = GTA Driving
    val showSpawnArea: Boolean = false,
) {
    val buttonMask: Int
        get() {
            var m = 0
            for (b in bindings) m = m or b.bit
            return m
        }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("kind", kind.name)
        put("x", x.toDouble())
        put("y", y.toDouble())
        put("w", w.toDouble())
        put("h", h.toDouble())
        put("label", label)
        put("subLabel", subLabel)
        put("badge", badge)
        if (icon != null) put("icon", icon.name)
        put("bindings", JSONArray().apply { bindings.forEach { put(it.name) } })
        put("tone", tone)
        put("edge", edge)
        put("style", style.name)
        put("floating", floating)
        put("cruiseNotch", cruiseNotch)
        put("compact", compact)
        put("inTopBar", inTopBar)
        put("modeGroup", modeGroup)
        put("showSpawnArea", showSpawnArea)
    }

    companion object {
        fun fromJson(obj: JSONObject): ControlSpec {
            val iconName = obj.optString("icon", "")
            val icon = if (iconName.isNotEmpty()) {
                runCatching { GlassIcon.valueOf(iconName) }.getOrNull()
            } else {
                null
            }
            val bindingsJson = obj.optJSONArray("bindings")
            val bindings = mutableListOf<InputFunction>()
            if (bindingsJson != null) {
                for (i in 0 until bindingsJson.length()) {
                    val bName = bindingsJson.optString(i)
                    runCatching { InputFunction.valueOf(bName) }.getOrNull()?.let { bindings.add(it) }
                }
            }
            return ControlSpec(
                id = obj.getString("id"),
                kind = runCatching { ControlKind.valueOf(obj.getString("kind")) }.getOrDefault(ControlKind.BUTTON),
                x = obj.getDouble("x").toFloat(),
                y = obj.getDouble("y").toFloat(),
                w = obj.getDouble("w").toFloat(),
                h = obj.getDouble("h").toFloat(),
                label = obj.optString("label", ""),
                subLabel = obj.optString("subLabel", ""),
                badge = obj.optString("badge", ""),
                icon = icon,
                bindings = bindings,
                tone = obj.optInt("tone", 0),
                edge = obj.optInt("edge", BezelEdge.RIGHT),
                style = runCatching { ControlStyle.valueOf(obj.optString("style", "KEYCAP")) }.getOrDefault(ControlStyle.KEYCAP),
                floating = obj.optBoolean("floating", false),
                cruiseNotch = obj.optBoolean("cruiseNotch", false),
                compact = obj.optBoolean("compact", false),
                inTopBar = obj.optBoolean("inTopBar", false),
                modeGroup = obj.optInt("modeGroup", 0),
                showSpawnArea = obj.optBoolean("showSpawnArea", false),
            )
        }
    }
}

data class LayoutProfile(
    val id: String,
    val name: String,
    val subtitle: String,
    val themeKey: ThemeKey,
    val emblemIcon: GlassIcon,
    val hasSubModes: Boolean = false,
    val isBuiltIn: Boolean = false,
    val controls: List<ControlSpec> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("subtitle", subtitle)
        put("themeKey", themeKey.name)
        put("emblemIcon", emblemIcon.name)
        put("hasSubModes", hasSubModes)
        put("controls", JSONArray().apply { controls.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(obj: JSONObject): LayoutProfile {
            val arr = obj.optJSONArray("controls") ?: JSONArray()
            val controls = ArrayList<ControlSpec>(arr.length())
            for (i in 0 until arr.length()) {
                controls.add(ControlSpec.fromJson(arr.getJSONObject(i)))
            }
            return LayoutProfile(
                id = obj.getString("id"),
                name = obj.getString("name"),
                subtitle = obj.optString("subtitle", "Custom Copy"),
                themeKey = runCatching { ThemeKey.valueOf(obj.optString("themeKey", "CRIMSON")) }.getOrDefault(ThemeKey.CRIMSON),
                emblemIcon = runCatching { GlassIcon.valueOf(obj.optString("emblemIcon", "COMBO_SUIT")) }.getOrDefault(GlassIcon.COMBO_SUIT),
                hasSubModes = obj.optBoolean("hasSubModes", false),
                isBuiltIn = false,
                controls = controls,
            )
        }
    }
}
