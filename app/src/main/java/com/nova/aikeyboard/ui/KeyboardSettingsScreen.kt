package com.nova.aikeyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nova.aikeyboard.MainViewModel
import com.nova.aikeyboard.data.EmojiStyle
import com.nova.aikeyboard.data.HapticStrength
import com.nova.aikeyboard.data.KeyboardHeight
import com.nova.aikeyboard.data.KeyboardSettings
import com.nova.aikeyboard.designsystem.theme.FluidColor
import com.nova.aikeyboard.designsystem.theme.KeyboardTheme
import com.nova.aikeyboard.designsystem.theme.LocalNovaPalette
import com.nova.aikeyboard.designsystem.theme.NovaPalettes

private val AccentOptions = listOf(
    0xFF7C5CFF, 0xFF3D7BFF, 0xFFFF4D8D, 0xFF00C2A8, 0xFFFF8A3D, 0xFF3ED598, 0xFFFFC53D
)

@Composable
fun KeyboardSettingsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    AppScreen(
        title = "Keyboard look & feel",
        subtitle = "Changes apply to the keyboard right away.",
        onBack = onBack
    ) {
        KeyboardPreview(settings)

        AppCard {
            CardTitle("Theme")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (theme in KeyboardTheme.entries) {
                    AppChip(text = theme.label, selected = settings.theme == theme) {
                        viewModel.updateSettings { it.copy(theme = theme) }
                    }
                }
            }
            when (settings.theme) {
                KeyboardTheme.TYPEWRITER -> BodyText("Aged paper keys with dark ink letters and monospaced typewriter text. Every key tap plays a mechanical typewriter click.")
                KeyboardTheme.FROSTED_GLASS -> BodyText("Milky frosted glass keys with white edges over a soft pastel background. Dark key text stays easy to read.")
                KeyboardTheme.LIQUID_GLASS -> {
                    BodyText("Glossy glass keys over a slowly moving multi-colour fluid background. Choose a fluid colour set:")
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (fluid in FluidColor.entries) {
                            AppChip(text = fluid.label, selected = settings.fluidColor == fluid) {
                                viewModel.updateSettings { it.copy(fluidColor = fluid) }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        AppCard {
            CardTitle("Accent colour")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppChip(text = "Theme default", selected = settings.customAccent == null) {
                    viewModel.updateSettings { it.copy(customAccent = null) }
                }
                for (accent in AccentOptions) {
                    AccentSwatch(
                        color = Color(accent),
                        selected = settings.customAccent == accent,
                        onClick = { viewModel.updateSettings { it.copy(customAccent = accent) } }
                    )
                }
            }
        }

        AppCard {
            CardTitle("Key opacity")
            BodyText("Transparency of the key caps. ${(settings.keyOpacity * 100).toInt()}%")
            var opacity by remember(settings.keyOpacity) { mutableFloatStateOf(settings.keyOpacity) }
            Slider(
                value = opacity,
                onValueChange = { opacity = it },
                onValueChangeFinished = {
                    viewModel.updateSettings { it.copy(keyOpacity = opacity) }
                },
                valueRange = 0.5f..1f,
                colors = SliderDefaults.colors(thumbColor = LocalNovaPalette.current.accent, activeTrackColor = LocalNovaPalette.current.accent)
            )
        }

        AppCard {
            CardTitle("Keyboard height")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (height in KeyboardHeight.entries) {
                    AppChip(text = "${height.label} (${height.rowHeightDp}dp)", selected = settings.height == height) {
                        viewModel.updateSettings { it.copy(height = height) }
                    }
                }
            }
        }

        AppCard {
            CardTitle("Key corner radius")
            BodyText("${settings.keyCornerRadiusDp} dp")
            var radius by remember(settings.keyCornerRadiusDp) { mutableFloatStateOf(settings.keyCornerRadiusDp.toFloat()) }
            Slider(
                value = radius,
                onValueChange = { radius = it },
                onValueChangeFinished = {
                    viewModel.updateSettings { it.copy(keyCornerRadiusDp = radius.toInt()) }
                },
                valueRange = 2f..22f,
                colors = SliderDefaults.colors(thumbColor = LocalNovaPalette.current.accent, activeTrackColor = LocalNovaPalette.current.accent)
            )
        }

        AppCard {
            CardTitle("Haptics and sound")
            AppSwitchRow(
                title = "Haptic feedback",
                subtitle = "Vibration when you press a key.",
                checked = settings.hapticsEnabled
            ) { checked -> viewModel.updateSettings { it.copy(hapticsEnabled = checked) } }
            if (settings.hapticsEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (strength in HapticStrength.entries) {
                        AppChip(text = strength.label, selected = settings.hapticStrength == strength) {
                            viewModel.updateSettings { it.copy(hapticStrength = strength) }
                        }
                    }
                }
            }
            AppSwitchRow(
                title = "Key sound",
                subtitle = "Plays the system keyboard click on other themes. The Typewriter theme always plays its own typewriter click. Depends on the device sound settings.",
                checked = settings.keySoundEnabled
            ) { checked -> viewModel.updateSettings { it.copy(keySoundEnabled = checked) } }
        }

        AppCard {
            CardTitle("Emoji style")
            BodyText("How emoji look inside the NOVA emoji picker. Every tap still types the real Unicode emoji, so other apps show emoji in their own style.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (style in EmojiStyle.entries) {
                    AppChip(text = style.label, selected = settings.emojiStyle == style) {
                        viewModel.updateSettings { it.copy(emojiStyle = style) }
                    }
                }
            }
            BodyText("iOS emoji: iOS 26.4 emoji font from the iOS Emoji Magisk module v26.4 by Keinta15 (Apple MFFM Color Emoji; artwork belongs to Apple Inc.). 19 of the newest emoji are not in that font and use the phone font. Emoji data: Unicode 18.0.")
        }

        AppCard {
            CardTitle("Typing aids")
            AppSwitchRow(
                title = "Word suggestions",
                subtitle = "Offline completion from a built-in word list. Your typing is not stored.",
                checked = settings.suggestionsEnabled
            ) { checked -> viewModel.updateSettings { it.copy(suggestionsEnabled = checked) } }
            AppSwitchRow(
                title = "Show AI toolbar",
                subtitle = "The row of AI, Grammar, Translate, Rewrite, Reply, Tone, Voice, Emoji, Clipboard and Settings buttons.",
                checked = settings.showToolbar
            ) { checked -> viewModel.updateSettings { it.copy(showToolbar = checked) } }
        }
    }
}

@Composable
private fun AccentSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(color)
            .border(2.dp, if (selected) Color.White else Color.Transparent, CircleShape)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
    )
}

@Composable
private fun KeyboardPreview(settings: KeyboardSettings) {
    val palette = NovaPalettes.of(settings.theme, settings.customAccent, settings.keyOpacity, settings.fluidColor)
    val typewriter = settings.theme == KeyboardTheme.TYPEWRITER
    val shape = RoundedCornerShape(settings.keyCornerRadiusDp.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.background)
            .border(1.dp, palette.keyBorder, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (letter in listOf("q", "w", "e", "r", "t")) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(settings.height.rowHeightDp.dp)
                        .clip(shape)
                        .background(palette.keyCap)
                        .border(1.dp, palette.keyBorder, shape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter,
                        color = palette.keyText,
                        fontSize = 18.sp,
                        fontFamily = if (typewriter) FontFamily.Monospace else null,
                        fontWeight = if (typewriter) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1.5f)
                    .height(settings.height.rowHeightDp.dp)
                    .clip(shape)
                    .background(Brush.horizontalGradient(listOf(palette.accent, palette.accentBlue)))
                    .border(1.dp, palette.keyBorder, shape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "↵", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PREVIEW · ${settings.theme.label.uppercase()} · ${settings.height.label.uppercase()}",
                color = palette.muted,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
