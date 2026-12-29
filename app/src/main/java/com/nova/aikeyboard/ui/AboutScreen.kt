package com.nova.aikeyboard.ui

import androidx.compose.runtime.Composable
import com.nova.aikeyboard.BuildConfig

@Composable
fun AboutScreen(onBack: () -> Unit) {
    AppScreen(
        title = "About NOVA",
        subtitle = "NOVA AI Keyboard v${BuildConfig.VERSION_NAME}",
        onBack = onBack
    ) {
        AppCard {
            CardTitle("Implemented in this build")
            for (line in listOf(
                "System keyboard: QWERTY, Shift, Caps Lock, backspace, Enter, cursor keys and selection-aware editing.",
                "Numbers and symbols layouts (?123 key).",
                "AI toolbar: AI, Grammar, Translate, Rewrite, Reply, Tone, Voice, Emoji, Clipboard and Settings.",
                "AI tools: grammar, spelling, rewrite, paraphrase, summarize, expand, shorten, reply and 8 tones.",
                "Translation through the configured AI provider (Gemini, OpenAI or OpenAI-compatible): Tanglish → English, Tamil → English, English → Tamil, Mixed → English, and Translate to any of 40 languages.",
                "Offline word suggestions from a built-in English word list.",
                "Emoji picker: official Unicode 18.0 dataset (3,963 emoji), 9 categories, search, recent, favorites, skin tones, families, professions, flags and search history. Two styles: iOS emoji (bundled iOS 26.4 emoji font) or system emoji. Every tap inserts the real Unicode emoji text.",
                "NOVA Live Voice: live speech recognition with Android SpeechRecognizer, auto language detection (Android 14+), 40 languages for translation, Original / Translation / Both modes and direct insertion into the active field.",
                "Clipboard panel: read only when you open it.",
                "Themes: NOVA Dark, Pure Black, Midnight Purple, Ocean Blue, Minimal Grey, Typewriter (paper keys, ink letters and a mechanical typewriter key click), Frosted Glass (milky glass keys over a soft pastel background) and Liquid Glass (glossy glass keys over a moving fluid background with Aurora, Ocean, Sunset and Candy colour sets). Custom accent, key opacity, height and corner radius.",
                "Haptics with strength, key sound toggle, word suggestions toggle and toolbar toggle.",
                "Encrypted API key storage (Android Keystore), connection test, privacy controls and local AI history (Room)."
            )) {
                BodyText("• $line")
            }
        }

        AppCard {
            CardTitle("Not implemented yet / limits")
            for (line in listOf(
                "Tanglish and Tamil translation quality depends on the AI model and needs testing on a device with a real API key.",
                "Speech recognition depends on the speech service installed on the phone. Tamil support and offline recognition depend on that service.",
                "There is no on-device offline AI model. AI tools need a configured provider and internet.",
                "There is no custom background image. Custom colours are limited to the accent colour.",
                "Word suggestions only complete the current word. There is no next-word prediction.",
                "Separate welcome, splash and onboarding screens are not built.",
                "iOS emoji use the iOS 26.4 emoji font from the iOS Emoji Magisk module v26.4 by Keinta15 (Apple MFFM Color Emoji, artwork belongs to Apple Inc.). 19 of the newest Emoji 17/18 entries are not in that font yet and use the phone font, or are hidden when the phone font cannot draw them.",
                "How emoji look inside other apps (WhatsApp, Instagram and so on) is controlled by those apps and the phone, not by NOVA."
            )) {
                BodyText("• $line")
            }
        }

        AppCard {
            CardTitle("Testing status")
            BodyText(
                "The emoji picker and the test field were checked on a phone with the iOS 26.4 emoji font (iOS look and Unicode insertion). Skin-tone hold was not checked on the phone. AI tools need a real API key to test."
            )
        }
    }
}
