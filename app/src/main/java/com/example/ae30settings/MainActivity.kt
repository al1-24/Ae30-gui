package com.example.ae30settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ae30settings.ui.DeviceScreen
import com.example.ae30settings.ui.SystemSettingsScreen
import com.example.ae30settings.ui.theme.Ae30Theme
import com.example.ae30settings.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Ae30Theme {
                val viewModel: SettingsViewModel = viewModel()
                AppNavigation(viewModel)
            }
        }
    }
}

@Composable
private fun AppNavigation(viewModel: SettingsViewModel) {
    var screen by remember { mutableStateOf("devices") }
    if (screen == "devices") {
        DeviceScreen(
            viewModel = viewModel,
            onGoToSettings = { screen = "settings" }
        )
    } else {
        SystemSettingsScreen(
            viewModel = viewModel,
            onBackToDevices = { screen = "devices" }
        )
    }
}
