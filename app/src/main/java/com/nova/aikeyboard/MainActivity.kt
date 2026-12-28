package com.nova.aikeyboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nova.aikeyboard.designsystem.theme.NovaPalettes
import com.nova.aikeyboard.designsystem.theme.NovaTheme
import com.nova.aikeyboard.ui.NovaApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            NovaTheme(palette = NovaPalettes.of(settings.theme, settings.customAccent, 1f, settings.fluidColor)) {
                NovaApp(viewModel = viewModel)
            }
        }
    }
}
