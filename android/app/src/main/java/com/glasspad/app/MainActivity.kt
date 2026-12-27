package com.glasspad.app

import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.Surface
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.glasspad.app.input.BezelEdge
import com.glasspad.app.input.Buttons
import com.glasspad.app.input.ControllerState
import com.glasspad.app.input.GameProfile
import com.glasspad.app.input.GtaMode
import com.glasspad.app.input.GyroSteerSource
import com.glasspad.app.input.HapticsEngine
import com.glasspad.app.input.LayoutZones
import com.glasspad.app.input.MultiTouchDispatcher
import com.glasspad.app.ui.ControllerScreen

class MainActivity : ComponentActivity() {
    private lateinit var controllerState: ControllerState
    private lateinit var layoutZones: LayoutZones
    private lateinit var haptics: HapticsEngine
    private lateinit var gyroSteer: GyroSteerSource
    private lateinit var dispatcher: MultiTouchDispatcher

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureFullscreen()

        controllerState = ControllerState()
        layoutZones = LayoutZones()
        haptics = HapticsEngine(applicationContext)
        gyroSteer = GyroSteerSource(applicationContext, controllerState)
        dispatcher = MultiTouchDispatcher(controllerState, layoutZones, haptics)
        updateGyroRotation()

        setContent {
            ControllerScreen(
                state = controllerState,
                layout = layoutZones,
                dispatcher = dispatcher,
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
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                handleHardwareBumperDown(Buttons.LB, BezelEdge.LEFT, tone = 0, isInitial = event.repeatCount == 0)
                true
            }

            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                handleHardwareBumperDown(Buttons.RB, BezelEdge.RIGHT, tone = 1, isInitial = event.repeatCount == 0)
                true
            }

            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                controllerState.hardwareButtonsMask = controllerState.hardwareButtonsMask and Buttons.LB.inv()
                controllerState.notifyChanged()
                true
            }

            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                controllerState.hardwareButtonsMask = controllerState.hardwareButtonsMask and Buttons.RB.inv()
                controllerState.notifyChanged()
                true
            }

            else -> super.onKeyUp(keyCode, event)
        }
    }

    private fun handleHardwareBumperDown(bit: Int, edge: Int, tone: Int, isInitial: Boolean) {
        controllerState.hardwareButtonsMask = controllerState.hardwareButtonsMask or bit
        if (isInitial) {
            haptics.buttonPress()
            controllerState.triggerEdgePulse(edge, tone)
        }
        controllerState.notifyChanged()
    }

    private fun shouldRunGyro(): Boolean {
        return controllerState.gyroEnabled &&
            controllerState.profile == GameProfile.VINEWOOD_DUSK &&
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
