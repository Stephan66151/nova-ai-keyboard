package com.nova.aikeyboard.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nova.aikeyboard.MainViewModel
import com.nova.aikeyboard.ai.AiProviderType

@Composable
fun PrivacyScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val provider = AiProviderType.fromId(settings.aiProviderId)

    AppScreen(
        title = "Privacy",
        subtitle = "NOVA is built to keep your typing private.",
        onBack = onBack
    ) {
        AppCard {
            CardTitle("What NOVA never does")
            for (line in listOf(
                "NOVA never sends typed text automatically.",
                "NOVA never sends passwords. AI tools, voice typing and word suggestions are off in password fields.",
                "NOVA never keeps a keystroke log. Word suggestions use a built-in word list only.",
                "NOVA never uploads clipboard text. The clipboard is read only when you open the Clipboard panel.",
                "NOVA has no analytics, ads or tracking SDKs."
            )) {
                BodyText("• $line")
            }
        }

        AppCard {
            CardTitle("When NOVA uses the network")
            for (line in listOf(
                "AI tools and Translate: only when you tap one. NOVA sends the selected text (or the whole field when nothing is selected) to the provider you configured. Requests use HTTPS.",
                "Voice typing and NOVA Live Voice: the speech service on your phone (for example the Google app) handles the audio. NOVA does not send audio to its own server.",
                "NOVA Live Voice translation: while Live Voice is on, the recognised text (not audio) is sent to the AI provider you configured. Translation stops as soon as you press Stop.",
                "Typing, themes, emoji artwork, clipboard and settings work offline. The iOS emoji font is bundled in the app; emoji are never sent anywhere."
            )) {
                BodyText("• $line")
            }
        }

        AppCard {
            CardTitle("Your controls")
            AppSwitchRow(
                title = "Enable AI tools",
                subtitle = "Turn off to block all AI and Translate requests from the keyboard.",
                checked = settings.aiEnabled
            ) { checked -> viewModel.updateSettings { it.copy(aiEnabled = checked) } }
            AppButton(
                text = "Delete AI history (${history.size} entries)",
                modifier = Modifier.fillMaxWidth(),
                primary = false,
                enabled = history.isNotEmpty()
            ) { viewModel.clearHistory() }
            AppButton(
                text = if (viewModel.hasKey) {
                    "Delete saved API key (${provider.label})"
                } else {
                    "No API key saved"
                },
                modifier = Modifier.fillMaxWidth(),
                primary = false,
                enabled = viewModel.hasKey
            ) { viewModel.deleteApiKey(provider.id) }
            BodyText("API keys are encrypted by Android Keystore. The NOVA source code contains no API keys.")
        }

        AppCard {
            CardTitle("Privacy policy")
            BodyText(
                "Short version: NOVA runs on your device. It stores your settings, emoji usage, AI history and encrypted API key on the device only. " +
                    "Text is shared with an AI provider only when you start an AI action, and with your phone's speech service only when you start voice typing. " +
                    "You can delete the AI history and the API key at any time on this screen. There is no account and no telemetry."
            )
        }
    }
}
