package com.arcadehub.app

import android.content.pm.ActivityInfo
import android.os.Bundle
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

class MainActivity : ComponentActivity() {

    private val viewModel: ArcadeHubViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            val landscapeLocked = state.preferences.landscapeLocked

            LaunchedEffect(landscapeLocked) {
                requestedOrientation = if (landscapeLocked) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            ArcadeHubTheme(themeMode = state.preferences.themeMode) {
                ArcadeHubApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.recordReturnedSessionIfAny()
        viewModel.refreshTelemetry()
    }

    override fun onDestroy() {
        ConsoleAudioHelper.release()
        super.onDestroy()
    }
}
