package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.DrivingCockpitScreen
import com.example.ui.theme.RealDriveTheme
import com.example.viewmodel.DrivingViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: DrivingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            RealDriveTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                DrivingCockpitScreen(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onLifecycleResume()
    }

    override fun onPause() {
        viewModel.onLifecyclePause()
        super.onPause()
    }
}
