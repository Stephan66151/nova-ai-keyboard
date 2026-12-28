package com.nova.aikeyboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nova.aikeyboard.BuildConfig
import com.nova.aikeyboard.KeyboardSetup
import com.nova.aikeyboard.MainViewModel
import com.nova.aikeyboard.data.EmojiStyle
import com.nova.aikeyboard.designsystem.theme.LocalNovaPalette
import android.view.ViewTreeObserver

@Composable
fun NovaHomeScreen(viewModel: MainViewModel, onNavigate: (AppScreen) -> Unit) {
    val context = LocalContext.current
    val palette = LocalNovaPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val iosEmojiFont = rememberIosEmojiFontFamily(settings.emojiStyle == EmojiStyle.IOS)
    var enabled by remember { mutableStateOf(KeyboardSetup.isNovaEnabled(context)) }
    var selected by remember { mutableStateOf(KeyboardSetup.isNovaSelected(context)) }
    var sample by remember { mutableStateOf("") }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                enabled = KeyboardSetup.isNovaEnabled(context)
                selected = KeyboardSetup.isNovaSelected(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Switching keyboards with the system picker may not pause the app, so
    // refresh the status also when the window gets focus again.
    val view = LocalView.current
    DisposableEffect(view) {
        val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) {
                enabled = KeyboardSetup.isNovaEnabled(context)
                selected = KeyboardSetup.isNovaSelected(context)
            }
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        onDispose { view.viewTreeObserver.removeOnWindowFocusChangeListener(listener) }
    }

    AppScreen(title = "NOVA", subtitle = "AI KEYBOARD · v${BuildConfig.VERSION_NAME}") {
        AppCard {
            CardTitle("Keyboard setup")
            StatusRow("Enabled in system settings", enabled, if (enabled) "Enabled" else "Not enabled")
            StatusRow("Selected as keyboard", selected, if (selected) "Active" else "Not selected")
            BodyText(
                when {
                    selected -> "NOVA is your active keyboard. Tap the field below to try it."
                    enabled -> "NOVA is enabled. Open the keyboard picker and select NOVA AI Keyboard."
                    else -> "Open keyboard settings, turn on NOVA AI Keyboard, then select it as your keyboard."
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppButton("Keyboard settings", Modifier.weight(1f)) {
                    KeyboardSetup.openEnableSettings(context)
                }
                AppButton(
                    text = "Choose keyboard",
                    modifier = Modifier.weight(1f),
                    primary = false,
                    enabled = enabled
                ) { KeyboardSetup.showKeyboardPicker(context) }
            }
        }

        AppCard {
            CardTitle("Try the keyboard")
            BodyText(
                "Tap the field and use the toolbar above the keys: AI, Grammar, Translate, Rewrite, Reply, Tone, Voice, Emoji, Clipboard and Settings. Use ?123 for numbers and symbols."
            )
            AppTextField(
                value = sample,
                onValueChange = { sample = it },
                placeholder = "Tap here and type...",
                singleLine = false,
                minLines = 3,
                fontFamily = iosEmojiFont
            )
        }

        Text(
            text = "SETTINGS",
            color = palette.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 4.dp)
        )

        AppNavRow(
            title = "AI tools & provider",
            subtitle = if (settings.aiEnabled) {
                "Add your Gemini or OpenAI key, test the connection, pick the model."
            } else {
                "AI features are currently off."
            }
        ) { onNavigate(AppScreen.AI) }

        AppNavRow(
            title = "Keyboard look & feel",
            subtitle = "${settings.theme.label} · ${settings.height.label} keys · haptics ${if (settings.hapticsEnabled) "on" else "off"}"
        ) { onNavigate(AppScreen.KEYBOARD) }

        AppNavRow(
            title = "AI history",
            subtitle = "AI requests saved on this device. You can delete them any time."
        ) { onNavigate(AppScreen.HISTORY) }

        AppNavRow(
            title = "Privacy",
            subtitle = "What NOVA sends, what it never sends, and delete controls."
        ) { onNavigate(AppScreen.PRIVACY) }

        AppNavRow(
            title = "About NOVA",
            subtitle = "Version, implemented features and known limits."
        ) { onNavigate(AppScreen.ABOUT) }
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean, value: String) {
    val palette = LocalNovaPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = palette.keyText,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = if (ok) palette.success else palette.muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
