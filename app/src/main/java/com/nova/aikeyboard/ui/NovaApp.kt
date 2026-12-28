package com.nova.aikeyboard.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.nova.aikeyboard.MainViewModel

enum class AppScreen { HOME, AI, KEYBOARD, HISTORY, PRIVACY, ABOUT }

@Composable
fun NovaApp(viewModel: MainViewModel) {
    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    BackHandler(enabled = screen != AppScreen.HOME) { screen = AppScreen.HOME }

    when (screen) {
        AppScreen.HOME -> NovaHomeScreen(viewModel = viewModel, onNavigate = { screen = it })
        AppScreen.AI -> AiSettingsScreen(viewModel = viewModel, onBack = { screen = AppScreen.HOME })
        AppScreen.KEYBOARD -> KeyboardSettingsScreen(viewModel = viewModel, onBack = { screen = AppScreen.HOME })
        AppScreen.HISTORY -> HistoryScreen(viewModel = viewModel, onBack = { screen = AppScreen.HOME })
        AppScreen.PRIVACY -> PrivacyScreen(viewModel = viewModel, onBack = { screen = AppScreen.HOME })
        AppScreen.ABOUT -> AboutScreen(onBack = { screen = AppScreen.HOME })
    }
}
