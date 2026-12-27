package com.glasspad.app.data

import com.glasspad.app.input.BezelEdge
import com.glasspad.app.ui.GlassIcon

/**
 * The four built-in read-only GlassPad layouts:
 * 1. Spider-Man (Queens Crimson)
 * 2. GTA V (Vinewood Dusk — On Foot & Driving morph)
 * 3. Xbox Series (Emerald Graphite — accurate asymmetric layout)
 * 4. PS5 DualSense (DualSense Ice — accurate symmetric layout + center touchpad)
 */
object BuiltInLayouts {
    const val ID_SPIDERMAN = "builtin_spiderman"
    const val ID_GTAV = "builtin_gtav"
    const val ID_XBOX = "builtin_xbox"
    const val ID_PS5 = "builtin_ps5"

    fun all(): List<LayoutProfile> = listOf(
        spiderMan(),
        gtaV(),
        xboxSeries(),
        ps5DualSense(),
    )

    fun spiderMan(): LayoutProfile = LayoutProfile(
        id = ID_SPIDERMAN,
        name = "Spider-Man",
        subtitle = "Queens Crimson",
        themeKey = ThemeKey.CRIMSON,
        emblemIcon = GlassIcon.WEB_PENDULUM,
        hasSubModes = false,
        isBuiltIn = true,
        controls = listOf(
            // Top strip: Scan (R3), Heal (Down), Camera (Up), Map, Pause
            ControlSpec("sm_scan", ControlKind.BUTTON, 0.28f, 0.5f, 0.088f, 1.0f, "SCAN", "", "", GlassIcon.SCAN, listOf(InputFunction.R3), 1, BezelEdge.TOP, ControlStyle.PILL, compact = true, inTopBar = true),
            ControlSpec("sm_heal", ControlKind.BUTTON, 0.39f, 0.5f, 0.088f, 1.0f, "HEAL", "", "", GlassIcon.HEAL, listOf(InputFunction.DPAD_DOWN), 1, BezelEdge.TOP, ControlStyle.PILL, compact = true, inTopBar = true),
            ControlSpec("sm_cam", ControlKind.BUTTON, 0.50f, 0.5f, 0.088f, 1.0f, "CAM", "", "", GlassIcon.CAMERA, listOf(InputFunction.DPAD_UP), 2, BezelEdge.TOP, ControlStyle.PILL, compact = true, inTopBar = true),
            ControlSpec("sm_map", ControlKind.BUTTON, 0.61f, 0.5f, 0.088f, 1.0f, "MAP", "", "", GlassIcon.MAP, listOf(InputFunction.VIEW_CREATE), 2, BezelEdge.TOP, ControlStyle.PILL, compact = true, inTopBar = true),
            ControlSpec("sm_pause", ControlKind.BUTTON, 0.72f, 0.5f, 0.092f, 1.0f, "PAUSE", "", "", GlassIcon.PAUSE, listOf(InputFunction.MENU_OPTIONS), 2, BezelEdge.TOP, ControlStyle.PILL, compact = true, inTopBar = true),

            // Left edge Aim (LT) bar (crosshair strictly here!)
            ControlSpec("sm_aim", ControlKind.SLIDER_Y, 0.045f, 0.50f, 0.078f, 0.90f, "AIM", "LT", "", GlassIcon.AIM_RETICLE, listOf(InputFunction.LT_L2), 1, BezelEdge.LEFT, ControlStyle.SLIDER),

            // Floating left Move thumbstick (double-ring thumb nub, NO crosshair)
            ControlSpec("sm_move", ControlKind.STICK_LEFT, 0.275f, 0.52f, 0.35f, 0.90f, "MOVE", "", "", GlassIcon.STICK_NUB, emptyList(), 0, BezelEdge.LEFT, ControlStyle.CIRCLE_CAP, floating = true),

            // Lifted Perch/Dive (L3) pill cleanly away from bottom gesture bar
            ControlSpec("sm_perch", ControlKind.BUTTON, 0.395f, 0.78f, 0.132f, 0.145f, "PERCH", "L3", "", GlassIcon.PERCH, listOf(InputFunction.L3), 1, BezelEdge.BOTTOM, ControlStyle.PILL),

            // Right edge: Gadget (RB) above tall Swing/Sprint (RT) with web-pendulum arc
            ControlSpec("sm_gadget", ControlKind.BUTTON, 0.935f, 0.11f, 0.118f, 0.15f, "GADGET", "RB", "", GlassIcon.GADGET_WHEEL, listOf(InputFunction.RB_R1), 1, BezelEdge.RIGHT, ControlStyle.PILL),
            ControlSpec("sm_swing", ControlKind.SLIDER_Y, 0.952f, 0.57f, 0.084f, 0.76f, "SWING", "RT", "", GlassIcon.WEB_PENDULUM, listOf(InputFunction.RT_R2), 0, BezelEdge.RIGHT, ControlStyle.SLIDER),

            // Combo pills above right thumb arc
            ControlSpec("sm_finish", ControlKind.COMBO, 0.555f, 0.11f, 0.108f, 0.145f, "FINISH", "A+B", "", GlassIcon.COMBO_FINISHER, listOf(InputFunction.A_CROSS, InputFunction.B_CIRCLE), 0, BezelEdge.RIGHT, ControlStyle.PILL),
            ControlSpec("sm_yank", ControlKind.COMBO, 0.675f, 0.11f, 0.108f, 0.145f, "YANK", "LB+RB", "", GlassIcon.COMBO_YANK, listOf(InputFunction.LB_L1, InputFunction.RB_R1), 1, BezelEdge.RIGHT, ControlStyle.PILL),
            ControlSpec("sm_suit", ControlKind.COMBO, 0.795f, 0.11f, 0.108f, 0.145f, "SUIT", "L3+R3", "", GlassIcon.COMBO_SUIT, listOf(InputFunction.L3, InputFunction.R3), 0, BezelEdge.RIGHT, ControlStyle.PILL),

            // Right thumb arc (generous gap between DODGE (B) and SWING (RT)!)
            ControlSpec("sm_attack", ControlKind.BUTTON, 0.59f, 0.58f, 0.125f, 0.29f, "ATTACK", "", "X", GlassIcon.ATTACK_STRIKE, listOf(InputFunction.X_SQUARE), 0, BezelEdge.RIGHT, ControlStyle.KEYCAP),
            ControlSpec("sm_strike", ControlKind.BUTTON, 0.715f, 0.36f, 0.102f, 0.235f, "STRIKE", "", "Y", GlassIcon.IMPACT_CHEVRON, listOf(InputFunction.Y_TRIANGLE), 1, BezelEdge.RIGHT, ControlStyle.KEYCAP),
            ControlSpec("sm_dodge", ControlKind.BUTTON, 0.818f, 0.57f, 0.102f, 0.235f, "DODGE", "", "B", GlassIcon.DODGE_CHEVRON, listOf(InputFunction.B_CIRCLE), 0, BezelEdge.RIGHT, ControlStyle.KEYCAP),
            ControlSpec("sm_zip", ControlKind.BUTTON, 0.718f, 0.79f, 0.104f, 0.235f, "ZIP", "", "A", GlassIcon.WEB_ZIP_ARC, listOf(InputFunction.A_CROSS), 1, BezelEdge.RIGHT, ControlStyle.KEYCAP),
        ),
    )

    fun gtaV(): LayoutProfile = LayoutProfile(
        id = ID_GTAV,
        name = "GTA V",
        subtitle = "Vinewood Dusk",
        themeKey = ThemeKey.VINEWOOD,
        emblemIcon = GlassIcon.CAR_SEDAN,
        hasSubModes = true,
        isBuiltIn = true,
        controls = listOf(
            // Shared compact top pills right of the centered ON FOOT / DRIVING toggle
            ControlSpec("gta_phone", ControlKind.BUTTON, 0.655f, 0.5f, 0.085f, 1.0f, "PHONE", "", "", GlassIcon.PHONE_MINIMAL, listOf(InputFunction.DPAD_UP), 1, BezelEdge.TOP, ControlStyle.PILL, compact = true, inTopBar = true, modeGroup = 0),
            ControlSpec("gta_map", ControlKind.BUTTON, 0.750f, 0.5f, 0.075f, 1.0f, "MAP", "", "", GlassIcon.MAP, listOf(InputFunction.VIEW_CREATE), 2, BezelEdge.TOP, ControlStyle.PILL, compact = true, inTopBar = true, modeGroup = 0),
            ControlSpec("gta_pause", ControlKind.BUTTON, 0.838f, 0.5f, 0.082f, 1.0f, "PAUSE", "", "", GlassIcon.PAUSE, listOf(InputFunction.MENU_OPTIONS), 2, BezelEdge.TOP, ControlStyle.PILL, compact = true, inTopBar = true, modeGroup = 0),

            // --- ON FOOT (modeGroup = 1) ---
            ControlSpec("gta_wheel", ControlKind.BUTTON, 0.062f, 0.11f, 0.112f, 0.15f, "WHEEL", "LB", "", GlassIcon.WEAPON_WHEEL, listOf(InputFunction.LB_L1), 0, BezelEdge.LEFT, ControlStyle.PILL, modeGroup = 1),
            ControlSpec("gta_aim", ControlKind.SLIDER_Y, 0.045f, 0.57f, 0.078f, 0.76f, "AIM", "LT", "", GlassIcon.AIM_RETICLE, listOf(InputFunction.LT_L2), 0, BezelEdge.LEFT, ControlStyle.SLIDER, modeGroup = 1),

            // Floating left Move stick (concentric thumb nub)
            ControlSpec("gta_move", ControlKind.STICK_LEFT, 0.25f, 0.53f, 0.30f, 0.90f, "MOVE", "", "", GlassIcon.STICK_NUB, emptyList(), 0, BezelEdge.LEFT, ControlStyle.CIRCLE_CAP, floating = true, modeGroup = 1),

            // Seamless Look pad (showSpawnArea = false — no faint outer box!) with breathing room left of JUMP (X)
            ControlSpec("gta_look", ControlKind.STICK_RIGHT, 0.535f, 0.57f, 0.25f, 0.74f, "LOOK", "", "", GlassIcon.STICK_NUB, emptyList(), 1, BezelEdge.RIGHT, ControlStyle.CIRCLE_CAP, floating = true, modeGroup = 1, showSpawnArea = false),

            // Tall right-edge FIRE (RT) trigger bar matching AIM (LT) + COVER (RB) + SPECIAL (L3+R3)
            ControlSpec("gta_special", ControlKind.COMBO, 0.675f, 0.11f, 0.132f, 0.145f, "SPECIAL", "L3+R3", "", GlassIcon.SPECIAL, listOf(InputFunction.L3, InputFunction.R3), 0, BezelEdge.RIGHT, ControlStyle.PILL, modeGroup = 1),
            ControlSpec("gta_cover", ControlKind.BUTTON, 0.818f, 0.11f, 0.112f, 0.145f, "COVER", "RB", "", GlassIcon.COVER, listOf(InputFunction.RB_R1), 1, BezelEdge.RIGHT, ControlStyle.PILL, modeGroup = 1),
            ControlSpec("gta_fire", ControlKind.SLIDER_Y, 0.952f, 0.50f, 0.082f, 0.90f, "FIRE", "RT", "", GlassIcon.FIRE_TRIGGER, listOf(InputFunction.RT_R2), 0, BezelEdge.RIGHT, ControlStyle.SLIDER, modeGroup = 1),

            // Right face cluster with extra breathing room from LOOK resting nub
            ControlSpec("gta_jump", ControlKind.BUTTON, 0.675f, 0.56f, 0.095f, 0.225f, "JUMP", "", "X", GlassIcon.JUMP, listOf(InputFunction.X_SQUARE), 0, BezelEdge.RIGHT, ControlStyle.KEYCAP, modeGroup = 1),
            ControlSpec("gta_car", ControlKind.BUTTON, 0.768f, 0.35f, 0.095f, 0.22f, "CAR", "", "Y", GlassIcon.CAR_SEDAN, listOf(InputFunction.Y_TRIANGLE), 1, BezelEdge.RIGHT, ControlStyle.KEYCAP, modeGroup = 1),
            ControlSpec("gta_reload", ControlKind.BUTTON, 0.848f, 0.56f, 0.095f, 0.225f, "RELOAD", "", "B", GlassIcon.RELOAD, listOf(InputFunction.B_CIRCLE), 0, BezelEdge.RIGHT, ControlStyle.KEYCAP, modeGroup = 1),
            ControlSpec("gta_sprint", ControlKind.BUTTON, 0.768f, 0.78f, 0.106f, 0.235f, "SPRINT", "", "A", GlassIcon.SPRINT, listOf(InputFunction.A_CROSS), 1, BezelEdge.RIGHT, ControlStyle.KEYCAP, modeGroup = 1),

            // --- DRIVING (modeGroup = 2) ---
            ControlSpec("drv_horn", ControlKind.BUTTON, 0.072f, 0.11f, 0.132f, 0.15f, "HORN", "L3", "", GlassIcon.HORN, listOf(InputFunction.L3), 0, BezelEdge.LEFT, ControlStyle.PILL, modeGroup = 2),
            ControlSpec("drv_brake", ControlKind.SLIDER_Y, 0.072f, 0.58f, 0.132f, 0.75f, "BRAKE", "LT", "", GlassIcon.BRAKE_BARS, listOf(InputFunction.LT_L2), 3, BezelEdge.LEFT, ControlStyle.SLIDER, modeGroup = 2),

            ControlSpec("drv_exit", ControlKind.BUTTON, 0.928f, 0.11f, 0.132f, 0.15f, "EXIT", "", "Y", GlassIcon.CAR_EXIT_SEDAN, listOf(InputFunction.Y_TRIANGLE), 1, BezelEdge.RIGHT, ControlStyle.PILL, modeGroup = 2),
            ControlSpec("drv_gas", ControlKind.SLIDER_Y, 0.928f, 0.58f, 0.132f, 0.75f, "GAS", "RT", "", GlassIcon.THROTTLE_BARS, listOf(InputFunction.RT_R2), 1, BezelEdge.RIGHT, ControlStyle.SLIDER, cruiseNotch = true, modeGroup = 2),

            ControlSpec("drv_driveby", ControlKind.COMBO, 0.305f, 0.20f, 0.22f, 0.20f, "DRIVE-BY", "LB+RB", "", GlassIcon.DRIVE_BY, listOf(InputFunction.LB_L1, InputFunction.RB_R1), 0, BezelEdge.TOP, ControlStyle.PILL, modeGroup = 2),
            ControlSpec("drv_hbrake", ControlKind.BUTTON, 0.695f, 0.20f, 0.22f, 0.20f, "H-BRAKE", "RB", "", GlassIcon.HANDBRAKE, listOf(InputFunction.RB_R1), 0, BezelEdge.RIGHT, ControlStyle.PILL, modeGroup = 2),

            ControlSpec("drv_steer", ControlKind.STEER_BAR, 0.50f, 0.72f, 0.68f, 0.43f, "STEER", "", "", GlassIcon.STEERING_ARC, emptyList(), 0, BezelEdge.BOTTOM, ControlStyle.KEYCAP, modeGroup = 2),
        ),
    )

    fun xboxSeries(): LayoutProfile = LayoutProfile(
        id = ID_XBOX,
        name = "Xbox Series",
        subtitle = "Emerald Graphite",
        themeKey = ThemeKey.XBOX,
        emblemIcon = GlassIcon.XBOX_RING,
        hasSubModes = false,
        isBuiltIn = true,
        controls = listOf(
            // Shoulders & Triggers (outer edges)
            ControlSpec("xb_lb", ControlKind.BUTTON, 0.11f, 0.10f, 0.16f, 0.145f, "LB", "", "", GlassIcon.SHOULDER_BAR, listOf(InputFunction.LB_L1), 2, BezelEdge.LEFT, ControlStyle.PILL),
            ControlSpec("xb_lt", ControlKind.SLIDER_Y, 0.055f, 0.56f, 0.088f, 0.74f, "LT", "", "", GlassIcon.BRAKE_BARS, listOf(InputFunction.LT_L2), 1, BezelEdge.LEFT, ControlStyle.SLIDER),

            ControlSpec("xb_rb", ControlKind.BUTTON, 0.89f, 0.10f, 0.16f, 0.145f, "RB", "", "", GlassIcon.SHOULDER_BAR, listOf(InputFunction.RB_R1), 2, BezelEdge.RIGHT, ControlStyle.PILL),
            ControlSpec("xb_rt", ControlKind.SLIDER_Y, 0.945f, 0.56f, 0.088f, 0.74f, "RT", "", "", GlassIcon.THROTTLE_BARS, listOf(InputFunction.RT_R2), 0, BezelEdge.RIGHT, ControlStyle.SLIDER),

            // Center VIEW / MENU pills
            ControlSpec("xb_view", ControlKind.BUTTON, 0.435f, 0.16f, 0.105f, 0.135f, "VIEW", "", "", GlassIcon.VIEW_PAGES, listOf(InputFunction.VIEW_CREATE), 2, BezelEdge.TOP, ControlStyle.PILL, compact = true),
            ControlSpec("xb_menu", ControlKind.BUTTON, 0.565f, 0.16f, 0.105f, 0.135f, "MENU", "", "", GlassIcon.MENU_LINES, listOf(InputFunction.MENU_OPTIONS), 2, BezelEdge.TOP, ControlStyle.PILL, compact = true),

            // Asymmetric Xbox left side: Left Stick (LS) upper-left, D-Pad lower-left
            ControlSpec("xb_ls", ControlKind.STICK_LEFT, 0.225f, 0.36f, 0.20f, 0.38f, "LS", "L3", "", GlassIcon.STICK_NUB, listOf(InputFunction.L3), 0, BezelEdge.LEFT, ControlStyle.CIRCLE_CAP, floating = false),
            ControlSpec("xb_dpad", ControlKind.DPAD, 0.295f, 0.735f, 0.17f, 0.38f, "D-PAD", "", "", GlassIcon.DPAD_CROSS, emptyList(), 2, BezelEdge.BOTTOM, ControlStyle.KEYCAP),

            // Asymmetric Xbox right side: A/B/X/Y diamond upper-right, Right Stick (RS) lower-right
            ControlSpec("xb_y", ControlKind.BUTTON, 0.775f, 0.245f, 0.09f, 0.205f, "Y", "", "", null, listOf(InputFunction.Y_TRIANGLE), 1, BezelEdge.RIGHT, ControlStyle.KEYCAP),
            ControlSpec("xb_x", ControlKind.BUTTON, 0.69f, 0.385f, 0.09f, 0.205f, "X", "", "", null, listOf(InputFunction.X_SQUARE), 1, BezelEdge.RIGHT, ControlStyle.KEYCAP),
            ControlSpec("xb_b", ControlKind.BUTTON, 0.86f, 0.385f, 0.09f, 0.205f, "B", "", "", null, listOf(InputFunction.B_CIRCLE), 3, BezelEdge.RIGHT, ControlStyle.KEYCAP),
            ControlSpec("xb_a", ControlKind.BUTTON, 0.775f, 0.525f, 0.09f, 0.205f, "A", "", "", null, listOf(InputFunction.A_CROSS), 0, BezelEdge.RIGHT, ControlStyle.KEYCAP),

            ControlSpec("xb_rs", ControlKind.STICK_RIGHT, 0.675f, 0.755f, 0.19f, 0.36f, "RS", "R3", "", GlassIcon.STICK_NUB, listOf(InputFunction.R3), 1, BezelEdge.BOTTOM, ControlStyle.CIRCLE_CAP, floating = false),
        ),
    )

    fun ps5DualSense(): LayoutProfile = LayoutProfile(
        id = ID_PS5,
        name = "PS5 DualSense",
        subtitle = "DualSense Ice",
        themeKey = ThemeKey.DUALSENSE,
        emblemIcon = GlassIcon.PS_TOUCHPAD,
        hasSubModes = false,
        isBuiltIn = true,
        controls = listOf(
            // L1 / L2 and R1 / R2 shoulders & triggers
            ControlSpec("ps_l1", ControlKind.BUTTON, 0.11f, 0.10f, 0.16f, 0.145f, "L1", "", "", GlassIcon.SHOULDER_BAR, listOf(InputFunction.LB_L1), 2, BezelEdge.LEFT, ControlStyle.PILL),
            ControlSpec("ps_l2", ControlKind.SLIDER_Y, 0.055f, 0.56f, 0.088f, 0.74f, "L2", "", "", GlassIcon.BRAKE_BARS, listOf(InputFunction.LT_L2), 0, BezelEdge.LEFT, ControlStyle.SLIDER),

            ControlSpec("ps_r1", ControlKind.BUTTON, 0.89f, 0.10f, 0.16f, 0.145f, "R1", "", "", GlassIcon.SHOULDER_BAR, listOf(InputFunction.RB_R1), 2, BezelEdge.RIGHT, ControlStyle.PILL),
            ControlSpec("ps_r2", ControlKind.SLIDER_Y, 0.945f, 0.56f, 0.088f, 0.74f, "R2", "", "", GlassIcon.THROTTLE_BARS, listOf(InputFunction.RT_R2), 1, BezelEdge.RIGHT, ControlStyle.SLIDER),

            // CREATE / OPTIONS flanking wide clickable Touchpad
            ControlSpec("ps_create", ControlKind.BUTTON, 0.32f, 0.13f, 0.10f, 0.13f, "CREATE", "", "", GlassIcon.VIEW_PAGES, listOf(InputFunction.VIEW_CREATE), 2, BezelEdge.TOP, ControlStyle.PILL, compact = true),
            ControlSpec("ps_options", ControlKind.BUTTON, 0.68f, 0.13f, 0.105f, 0.13f, "OPTIONS", "", "", GlassIcon.MENU_LINES, listOf(InputFunction.MENU_OPTIONS), 2, BezelEdge.TOP, ControlStyle.PILL, compact = true),
            ControlSpec("ps_touchpad", ControlKind.TOUCHPAD, 0.50f, 0.255f, 0.26f, 0.28f, "TOUCHPAD", "", "", GlassIcon.PS_TOUCHPAD, listOf(InputFunction.TOUCHPAD), 0, BezelEdge.TOP, ControlStyle.KEYCAP),

            // Symmetric upper-left D-Pad
            ControlSpec("ps_dpad", ControlKind.DPAD, 0.22f, 0.385f, 0.17f, 0.38f, "D-PAD", "", "", GlassIcon.DPAD_CROSS, emptyList(), 2, BezelEdge.LEFT, ControlStyle.KEYCAP),

            // Symmetric upper-right Triangle / Circle / Cross / Square diamond
            ControlSpec("ps_tri", ControlKind.BUTTON, 0.78f, 0.245f, 0.09f, 0.205f, "", "", "", GlassIcon.PS_TRIANGLE, listOf(InputFunction.Y_TRIANGLE), 1, BezelEdge.RIGHT, ControlStyle.KEYCAP),
            ControlSpec("ps_sq", ControlKind.BUTTON, 0.695f, 0.385f, 0.09f, 0.205f, "", "", "", GlassIcon.PS_SQUARE, listOf(InputFunction.X_SQUARE), 1, BezelEdge.RIGHT, ControlStyle.KEYCAP),
            ControlSpec("ps_cir", ControlKind.BUTTON, 0.865f, 0.385f, 0.09f, 0.205f, "", "", "", GlassIcon.PS_CIRCLE, listOf(InputFunction.B_CIRCLE), 3, BezelEdge.RIGHT, ControlStyle.KEYCAP),
            ControlSpec("ps_cross", ControlKind.BUTTON, 0.78f, 0.525f, 0.09f, 0.205f, "", "", "", GlassIcon.PS_CROSS, listOf(InputFunction.A_CROSS), 0, BezelEdge.RIGHT, ControlStyle.KEYCAP),

            // Parallel symmetric lower L3 / R3 sticks
            ControlSpec("ps_l3", ControlKind.STICK_LEFT, 0.34f, 0.755f, 0.19f, 0.36f, "L3", "", "", GlassIcon.STICK_NUB, listOf(InputFunction.L3), 0, BezelEdge.BOTTOM, ControlStyle.CIRCLE_CAP, floating = false),
            ControlSpec("ps_r3", ControlKind.STICK_RIGHT, 0.66f, 0.755f, 0.19f, 0.36f, "R3", "", "", GlassIcon.STICK_NUB, listOf(InputFunction.R3), 1, BezelEdge.BOTTOM, ControlStyle.CIRCLE_CAP, floating = false),
        ),
    )
}
