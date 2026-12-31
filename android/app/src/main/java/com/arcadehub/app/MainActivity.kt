package com.arcadehub.app

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.arcadehub.app.ui.ArcadeHubApp
import com.arcadehub.app.ui.ArcadeHubViewModel
import com.arcadehub.app.ui.theme.ArcadeHubTheme
import com.arcadehub.app.utils.ConsoleAudioHelper
import com.arcadehub.app.utils.GamepadEventBus

class MainActivity : ComponentActivity() {

    private val viewModel: ArcadeHubViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            val landscapeLocked = state.preferences.landscapeLocked
            val keepScreenOn = state.preferences.keepScreenOn

            LaunchedEffect(landscapeLocked) {
                requestedOrientation = if (landscapeLocked) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            LaunchedEffect(keepScreenOn) {
                if (keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            ArcadeHubTheme(themeMode = state.preferences.themeMode) {
                ArcadeHubApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.restoreSystemDisplayIfNeeded()
        viewModel.recordReturnedSessionIfAny()
        viewModel.refreshTelemetry()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (GamepadEventBus.isTesterActive) {
            val handled = GamepadEventBus.onKeyEvent?.invoke(event) ?: false
            if (handled) return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (GamepadEventBus.isTesterActive) {
            val handled = GamepadEventBus.onMotionEvent?.invoke(ev) ?: false
            if (handled) return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun onDestroy() {
        ConsoleAudioHelper.release()
        super.onDestroy()
    }
}
