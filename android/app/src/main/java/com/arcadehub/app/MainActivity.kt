package com.arcadehub.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.arcadehub.app.ui.ArcadeHubApp
import com.arcadehub.app.ui.ArcadeHubViewModel
import com.arcadehub.app.ui.theme.ArcadeHubTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ArcadeHubViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            ArcadeHubTheme(themeMode = state.preferences.themeMode) {
                ArcadeHubApp(viewModel = viewModel)
            }
        }
    }
}
