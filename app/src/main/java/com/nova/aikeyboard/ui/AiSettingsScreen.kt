package com.nova.aikeyboard.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nova.aikeyboard.ConnectionStatus
import com.nova.aikeyboard.MainViewModel
import com.nova.aikeyboard.ai.AiProviderType
import com.nova.aikeyboard.designsystem.theme.LocalNovaPalette

@Composable
fun AiSettingsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val palette = LocalNovaPalette.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val provider = AiProviderType.fromId(settings.aiProviderId)
    var keyInput by remember(provider.id) { mutableStateOf("") }
    var modelInput by remember(provider.id) { mutableStateOf("") }
    var modelInitialized by remember(provider.id) { mutableStateOf(false) }
    if (!modelInitialized && settings.aiProviderId == provider.id) {
        modelInput = settings.aiModel
        modelInitialized = true
    }

    AppScreen(
        title = "AI tools & provider",
        subtitle = "Keys are stored encrypted with Android Keystore.",
        onBack = onBack
    ) {
        AppCard {
            CardTitle("AI features")
            AppSwitchRow(
                title = "Enable AI tools",
                subtitle = "Turn off to stop all AI use in the keyboard. Typing still works offline.",
                checked = settings.aiEnabled
            ) { checked -> viewModel.updateSettings { it.copy(aiEnabled = checked) } }
            BodyText(
                "NOVA sends text only when you tap an AI or Translate tool. It never sends typed text automatically. AI tools are always off in password fields."
            )
        }

        AppCard {
            CardTitle("Provider")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (type in AiProviderType.entries) {
                    AppChip(text = type.label, selected = provider == type) {
                        viewModel.selectProvider(type)
                    }
                }
            }
            BodyText(
                when (provider) {
                    AiProviderType.GEMINI ->
                        "Gemini API has a free tier from Google AI Studio (aistudio.google.com/apikey). Free tiers have daily limits and are not unlimited."
                    AiProviderType.OPENAI ->
                        "OpenAI API is paid and billed by OpenAI. Create a key at platform.openai.com/api-keys."
                    AiProviderType.COMPATIBLE ->
                        "Any server that supports the OpenAI chat completions API, for example a local model server. Use only servers you trust."
                }
            )
        }

        AppCard {
            CardTitle("API key")
            Text(
                text = if (viewModel.hasKey) "Saved for ${provider.label}" else "No key saved for ${provider.label}",
                color = if (viewModel.hasKey) palette.success else palette.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            AppTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                placeholder = if (viewModel.hasKey) "Enter a new key to replace it" else "Paste your API key",
                visualTransformation = PasswordVisualTransformation()
            )
            viewModel.keyStoreError?.let { message ->
                Text(text = message, color = palette.error, fontSize = 12.sp)
            }
            viewModel.keyNotice?.let { message ->
                Text(text = message, color = palette.success, fontSize = 12.sp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppButton("Save key", Modifier.weight(1f)) {
                    viewModel.saveApiKey(provider.id, keyInput) {
                        keyInput = ""
                    }
                }
                AppButton(
                    text = "Delete key",
                    modifier = Modifier.weight(1f),
                    primary = false,
                    enabled = viewModel.hasKey
                ) {
                    keyInput = ""
                    viewModel.deleteApiKey(provider.id)
                }
            }
        }

        AppCard {
            CardTitle("Model")
            AppTextField(
                value = modelInput,
                onValueChange = { value ->
                    modelInput = value
                    viewModel.updateSettings { it.copy(aiModel = value) }
                },
                placeholder = provider.defaultModel.ifBlank { "Model name, for example gpt-4o-mini" }
            )
            if (provider == AiProviderType.COMPATIBLE) {
                var baseUrl by remember(settings.aiBaseUrl) { mutableStateOf(settings.aiBaseUrl) }
                AppTextField(
                    value = baseUrl,
                    onValueChange = { value ->
                        baseUrl = value
                        viewModel.updateSettings { it.copy(aiBaseUrl = value) }
                    },
                    placeholder = "Base URL, for example https://example.com/v1"
                )
            }
            BodyText(
                if (provider == AiProviderType.COMPATIBLE) {
                    "The base URL must serve /chat/completions. Enter the model name your server uses."
                } else {
                    "Default for ${provider.label}: ${provider.defaultModel}. The model must exist on your provider account."
                }
            )
        }

        AppCard {
            CardTitle("Connection test")
            AppButton(
                text = "Test connection",
                modifier = Modifier.fillMaxWidth(),
                enabled = viewModel.connectionStatus != ConnectionStatus.Testing
            ) {
                if (keyInput.isNotBlank()) {
                    // Save the pasted key first, then test it with the right provider.
                    viewModel.saveApiKey(provider.id, keyInput) {
                        keyInput = ""
                        viewModel.testConnection()
                    }
                } else {
                    viewModel.testConnection()
                }
            }
            when (val status = viewModel.connectionStatus) {
                ConnectionStatus.Idle -> BodyText(
                    "Sends a small test request (\"Reply OK\") to check the key, model and network."
                )
                ConnectionStatus.Testing -> Text(
                    text = "Testing connection...",
                    color = palette.muted,
                    fontSize = 13.sp
                )
                is ConnectionStatus.Success -> Text(
                    text = status.message,
                    color = palette.success,
                    fontSize = 13.sp
                )
                is ConnectionStatus.Failure -> Text(
                    text = status.message,
                    color = palette.error,
                    fontSize = 13.sp
                )
            }
        }
    }
}
