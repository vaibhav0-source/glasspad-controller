package com.glasspad.app

import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.Surface
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.glasspad.app.data.AppSettings
import com.glasspad.app.data.LayoutProfile
import com.glasspad.app.data.LayoutRepository
import com.glasspad.app.data.SettingsStore
import com.glasspad.app.input.ActiveLayout
import com.glasspad.app.input.BezelEdge
import com.glasspad.app.input.Buttons
import com.glasspad.app.input.ControllerState
import com.glasspad.app.input.GtaMode
import com.glasspad.app.input.GyroSteerSource
import com.glasspad.app.input.HapticsEngine
import com.glasspad.app.input.MultiTouchDispatcher
import com.glasspad.app.ui.ControllerScreen
import com.glasspad.app.ui.HomeScreen
import com.glasspad.app.ui.LayoutEditorScreen

private sealed class AppRoute {
    data object Home : AppRoute()
    data class Play(val profile: LayoutProfile) : AppRoute()
    data class Edit(val copyDraft: LayoutProfile) : AppRoute()
}

class MainActivity : ComponentActivity() {
    private lateinit var settingsStore: SettingsStore
    private lateinit var layoutRepo: LayoutRepository
    private lateinit var controllerState: ControllerState
    private lateinit var activeLayout: ActiveLayout
    private lateinit var haptics: HapticsEngine
    private lateinit var gyroSteer: GyroSteerSource
    private lateinit var dispatcher: MultiTouchDispatcher

    @Volatile
    private var currentRoute: AppRoute = AppRoute.Home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureFullscreen()

        settingsStore = SettingsStore(applicationContext)
        layoutRepo = LayoutRepository(applicationContext)
        controllerState = ControllerState().apply {
            settings = settingsStore.load()
        }
        activeLayout = ActiveLayout()
        haptics = HapticsEngine(applicationContext)
        gyroSteer = GyroSteerSource(applicationContext, controllerState)
        dispatcher = MultiTouchDispatcher(controllerState, activeLayout, haptics)
        updateGyroRotation()

        setContent {
            val builtIns = remember { layoutRepo.builtIns() }
            var copies by remember { mutableStateOf(layoutRepo.loadCopies()) }
            var settings by remember { mutableStateOf(controllerState.settings) }
            var route by remember { mutableStateOf<AppRoute>(AppRoute.Home) }

            fun navigate(next: AppRoute) {
                if (next !is AppRoute.Play) {
                    gyroSteer.stop()
                    dispatcher.reset()
                    controllerState.hardwareButtonsMask = 0
                }
                currentRoute = next
                route = next
            }

            fun updateSettings(next: AppSettings) {
                settings = next
                controllerState.settings = next
                settingsStore.save(next)
            }

            when (val active = route) {
                AppRoute.Home -> {
                    HomeScreen(
                        builtInProfiles = builtIns,
                        customCopies = copies,
                        settings = settings,
                        onPlay = { profile ->
                            controllerState.bindProfile(profile)
                            navigate(AppRoute.Play(profile))
                        },
                        onCustomizeAsCopy = { source ->
                            // Always clones into a brand-new editable copy — built-in presets stay read-only.
                            val copy = layoutRepo.createCopyFrom(source, copies)
                            navigate(AppRoute.Edit(copy))
                        },
                        onDuplicateCopy = { copy ->
                            val dup = layoutRepo.createCopyFrom(copy, copies)
                            layoutRepo.saveCopy(dup)
                            copies = layoutRepo.loadCopies()
                        },
                        onDeleteCopy = { copy ->
                            layoutRepo.deleteCopy(copy.id)
                            copies = layoutRepo.loadCopies()
                        },
                        onSettingsChange = ::updateSettings,
                    )
                }

                is AppRoute.Play -> {
                    ControllerScreen(
                        profile = active.profile,
                        state = controllerState,
                        layout = activeLayout,
                        dispatcher = dispatcher,
                        onBackHome = { navigate(AppRoute.Home) },
                        onGyroStateChanged = { shouldRun ->
                            if (shouldRun) {
                                updateGyroRotation()
                                gyroSteer.start()
                            } else {
                                gyroSteer.stop()
                            }
                        },
                    )
                }

                is AppRoute.Edit -> {
                    LayoutEditorScreen(
                        initialCopy = active.copyDraft,
                        depth3d = settings.depth3d,
                        onSave = { savedCopy ->
                            layoutRepo.saveCopy(savedCopy)
                            copies = layoutRepo.loadCopies()
                            navigate(AppRoute.Home)
                        },
                        onCancel = { navigate(AppRoute.Home) },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        updateGyroRotation()
        if (shouldRunGyro()) {
            gyroSteer.start()
        }
    }

    override fun onPause() {
        super.onPause()
        gyroSteer.stop()
        dispatcher.reset()
        controllerState.hardwareButtonsMask = 0
        controllerState.notifyChanged()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateGyroRotation()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val interceptBumpers = currentRoute is AppRoute.Play && controllerState.settings.volBumpersEnabled
        if (interceptBumpers) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    handleHardwareBumperDown(Buttons.LB, BezelEdge.LEFT, tone = 0, isInitial = event.repeatCount == 0)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    handleHardwareBumperDown(Buttons.RB, BezelEdge.RIGHT, tone = 1, isInitial = event.repeatCount == 0)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val interceptBumpers = currentRoute is AppRoute.Play && controllerState.settings.volBumpersEnabled
        if (interceptBumpers) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    controllerState.hardwareButtonsMask = controllerState.hardwareButtonsMask and Buttons.LB.inv()
                    controllerState.notifyChanged()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    controllerState.hardwareButtonsMask = controllerState.hardwareButtonsMask and Buttons.RB.inv()
                    controllerState.notifyChanged()
                    return true
                }
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun handleHardwareBumperDown(bit: Int, edge: Int, tone: Int, isInitial: Boolean) {
        controllerState.hardwareButtonsMask = controllerState.hardwareButtonsMask or bit
        if (isInitial) {
            if (controllerState.settings.hapticsEnabled) haptics.buttonPress()
            controllerState.triggerEdgePulse(edge, tone)
        }
        controllerState.notifyChanged()
    }

    private fun shouldRunGyro(): Boolean {
        return currentRoute is AppRoute.Play &&
            controllerState.gyroEnabled &&
            controllerState.hasSubModes &&
            controllerState.gtaMode == GtaMode.DRIVING
    }

    private fun updateGyroRotation() {
        val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.rotation ?: Surface.ROTATION_90
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.rotation
        }
        gyroSteer.setDisplayRotation(rotation)
    }

    private fun configureFullscreen() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        hideSystemBars()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
