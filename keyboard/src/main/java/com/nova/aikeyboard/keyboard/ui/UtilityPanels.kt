package com.nova.aikeyboard.keyboard.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.aikeyboard.ai.AiTool
import com.nova.aikeyboard.data.VoiceInsertMode
import com.nova.aikeyboard.data.VoiceOutputMode
import com.nova.aikeyboard.designsystem.theme.LocalNovaPalette
import com.nova.aikeyboard.keyboard.AiChooserKind
import com.nova.aikeyboard.keyboard.LiveVoiceUiState
import com.nova.aikeyboard.keyboard.NovaKeyboardSession
import com.nova.aikeyboard.voice.VoiceLanguages

@Composable
fun ClipboardPanel(session: NovaKeyboardSession, modifier: Modifier = Modifier) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(PanelHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PanelHeader(
            title = "Clipboard",
            subtitle = "Read only when you open this panel. Nothing is uploaded.",
            onClose = { session.closePanel() }
        )
        val message = session.clipboardMessage
        if (message != null) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(text = message, color = palette.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (item in session.clipboardItems) {
                    val interaction = remember { MutableInteractionSource() }
                    val shape = RoundedCornerShape(10.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(palette.keyCap)
                            .border(1.dp, palette.keyBorder, shape)
                            .clickable(interactionSource = interaction, indication = null) {
                                feedback()
                                session.pasteClipboard(item)
                            }
                            .padding(10.dp)
                    ) {
                        Text(
                            text = item,
                            color = palette.keyText,
                            fontSize = 13.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(text = "Tap to paste", color = palette.muted, fontSize = 10.sp)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton("Refresh", Modifier.weight(1f)) { session.refreshClipboard() }
            ActionButton("Back to keys", Modifier.weight(1f), primary = true) { session.closePanel() }
        }
    }
}

@Composable
fun VoicePanel(session: NovaKeyboardSession, modifier: Modifier = Modifier) {
    val palette = LocalNovaPalette.current
    val settings = session.settings
    val state = session.liveVoiceState
    val active = session.liveVoiceActive
    val paused = session.liveVoicePaused
    val inputAuto = settings.voiceInputLanguage == VoiceLanguages.AUTO
    val target = VoiceLanguages.byCode(settings.voiceTargetLanguage)
    val languages = VoiceLanguages.all
    val orderedTargets = remember(settings.voiceFavouriteTargets, settings.voiceRecentTargets) {
        val favourites = settings.voiceFavouriteTargets.mapNotNull { code -> languages.firstOrNull { it.code == code } }
        val recent = settings.voiceRecentTargets.mapNotNull { code -> languages.firstOrNull { it.code == code } }
        (favourites + recent + languages).distinctBy { it.code }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(PanelHeight + 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PanelHeader(
            title = "NOVA Live Voice",
            subtitle = "Speak in any language. NOVA translates and types it.",
            onClose = {
                session.stopLiveVoice()
                session.closePanel()
            }
        )
        VoiceChipRow(label = "Input") {
            VoiceChip(VoiceLanguages.AUTO_LABEL, inputAuto) {
                session.setVoiceInputLanguage(VoiceLanguages.AUTO)
            }
            for (language in languages) {
                VoiceChip(language.label, !inputAuto && settings.voiceInputLanguage == language.code) {
                    session.setVoiceInputLanguage(language.code)
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = "Target", color = palette.muted, fontSize = 10.sp, modifier = Modifier.width(40.dp))
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (language in orderedTargets) {
                    val favourite = language.code in settings.voiceFavouriteTargets
                    VoiceChip(
                        label = if (favourite) "★ ${language.label}" else language.label,
                        selected = language.code == target.code
                    ) { session.setVoiceTargetLanguage(language.code) }
                }
            }
            val targetFavourite = target.code in settings.voiceFavouriteTargets
            VoiceChip(if (targetFavourite) "★" else "☆", targetFavourite) {
                session.toggleVoiceFavouriteTarget(target.code)
            }
        }
        VoiceChipRow(label = "Output") {
            VoiceChip(
                label = if (settings.liveTranslateEnabled) "Live translate ON" else "Live translate OFF",
                selected = settings.liveTranslateEnabled
            ) { session.setLiveTranslateEnabled(!settings.liveTranslateEnabled) }
            for (mode in VoiceOutputMode.entries) {
                VoiceChip(mode.label, settings.voiceOutputMode == mode) { session.setVoiceOutputMode(mode) }
            }
        }
        VoiceChipRow(label = "Insert") {
            for (mode in VoiceInsertMode.entries) {
                VoiceChip(mode.label, settings.voiceInsertMode == mode) { session.setVoiceInsertMode(mode) }
            }
        }
        VoiceResultArea(
            state = state,
            active = active,
            paused = paused,
            targetLabel = target.label,
            inputAuto = inputAuto,
            inputLabel = if (inputAuto) VoiceLanguages.AUTO_LABEL else VoiceLanguages.byCode(settings.voiceInputLanguage).label,
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ActionButton(
                text = if (active) "Stop" else "Start listening",
                modifier = Modifier.weight(1.4f),
                primary = true
            ) {
                if (active) session.stopLiveVoice() else session.startLiveVoice()
            }
            ActionButton(
                text = if (paused) "Resume" else "Pause",
                modifier = Modifier.weight(1f),
                enabled = active || paused
            ) {
                if (paused) session.resumeLiveVoice() else session.pauseLiveVoice()
            }
            ActionButton(
                text = "Retry",
                modifier = Modifier.weight(0.8f),
                enabled = state is LiveVoiceUiState.Error
            ) { session.retryLiveVoice() }
            ActionButton(
                text = "Clear",
                modifier = Modifier.weight(0.8f),
                enabled = state !is LiveVoiceUiState.Idle
            ) { session.clearLiveVoice() }
        }
    }
}

@Composable
private fun VoiceResultArea(
    state: LiveVoiceUiState,
    active: Boolean,
    paused: Boolean,
    targetLabel: String,
    inputAuto: Boolean,
    inputLabel: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalNovaPalette.current
    val original: String?
    val translated: String?
    val sourceLabel: String?
    val status: String
    val error: String?
    when (state) {
        LiveVoiceUiState.Idle -> {
            original = null
            translated = null
            sourceLabel = null
            error = null
            status = if (paused) "Paused" else if (active) "Listening…" else "Ready"
        }
        LiveVoiceUiState.RequestingPermission -> {
            original = null
            translated = null
            sourceLabel = null
            error = null
            status = "Waiting for microphone permission…"
        }
        is LiveVoiceUiState.Listening -> {
            original = state.partial?.takeIf { it.isNotBlank() }
            translated = null
            sourceLabel = state.detectedSource
            error = null
            status = if (paused) "Paused" else if (original != null) "Recognizing…" else "Listening…"
        }
        is LiveVoiceUiState.Recognizing -> {
            original = state.partial?.takeIf { it.isNotBlank() }
            translated = null
            sourceLabel = state.detectedSource
            error = null
            status = "Recognizing…"
        }
        is LiveVoiceUiState.Translating -> {
            original = state.original
            translated = null
            sourceLabel = state.detectedSource
            error = null
            status = "Translating to $targetLabel…"
        }
        is LiveVoiceUiState.Result -> {
            original = state.original
            translated = state.translated
            sourceLabel = state.detectedSource
            error = null
            status = when {
                paused -> "Paused · Inserted"
                active -> "Listening…"
                else -> "Completed · Inserted"
            }
        }
        is LiveVoiceUiState.Error -> {
            original = state.original
            translated = null
            sourceLabel = null
            error = state.message
            status = "Stopped"
        }
    }
    val pulsing = state is LiveVoiceUiState.Listening || state is LiveVoiceUiState.Recognizing ||
        state is LiveVoiceUiState.Translating || (state is LiveVoiceUiState.Result && active)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.keyCap)
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (pulsing && !paused) VoicePulseDot(palette.accentLight)
            Text(
                text = status,
                color = if (error != null) palette.error else palette.accentLight,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${sourceLabel ?: inputLabel} → $targetLabel",
                color = palette.muted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (original != null) {
            Text(text = "Heard", color = palette.muted, fontSize = 10.sp)
            Text(text = original, color = palette.keyText, fontSize = 14.sp)
        }
        if (translated != null) {
            Text(text = "Translation · $targetLabel", color = palette.muted, fontSize = 10.sp)
            Text(text = translated, color = palette.keyText, fontSize = 14.sp)
        }
        if (error != null) {
            Text(text = error, color = palette.error, fontSize = 12.sp)
        }
        if (error == null && original == null && !active && !paused) {
            Text(
                text = "Tap Start listening, or hold the mic button in the toolbar to speak. Release to finish. " +
                    "Double-tap the mic button to switch languages. Example: \"Na tomorrow school poren.\" " +
                    "Speech goes to your phone's speech service. Translation text goes to your AI provider only while you use Live Voice.",
                color = palette.muted,
                fontSize = 12.sp
            )
        }
        if (active && !paused && state is LiveVoiceUiState.Listening && original == null) {
            Text(
                text = if (inputAuto) {
                    "Speak now. Auto detect uses your phone's speech service."
                } else {
                    "Speak now."
                },
                color = palette.muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun VoiceChipRow(label: String, content: @Composable RowScope.() -> Unit) {
    val palette = LocalNovaPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, color = palette.muted, fontSize = 10.sp, modifier = Modifier.width(40.dp))
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun VoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .height(26.dp)
            .clip(shape)
            .background(if (selected) palette.accent else palette.keyCapSpecial)
            .border(1.dp, if (selected) palette.accentLight else palette.keyBorder, shape)
            .clickable(interactionSource = interaction, indication = null) {
                feedback()
                onClick()
            }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else palette.keyText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun VoicePulseDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "voice-pulse")
    val pulseScale by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(animation = tween(550), repeatMode = RepeatMode.Reverse),
        label = "voice-pulse-scale"
    )
    Box(
        modifier = Modifier
            .size(10.dp)
            .scale(pulseScale)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * Language switch panel for NOVA Live Voice. Opened and closed by
 * double-tapping the mic button in the toolbar.
 */
@Composable
fun VoiceLanguageSwitchPanel(session: NovaKeyboardSession, modifier: Modifier = Modifier) {
    val palette = LocalNovaPalette.current
    val settings = session.settings
    val inputAuto = settings.voiceInputLanguage == VoiceLanguages.AUTO
    val target = VoiceLanguages.byCode(settings.voiceTargetLanguage)
    val languages = VoiceLanguages.all
    val orderedTargets = remember(settings.voiceFavouriteTargets, settings.voiceRecentTargets) {
        val favourites = settings.voiceFavouriteTargets.mapNotNull { code -> languages.firstOrNull { it.code == code } }
        val recent = settings.voiceRecentTargets.mapNotNull { code -> languages.firstOrNull { it.code == code } }
        (favourites + recent + languages).distinctBy { it.code }
    }
    val inputLabel = if (inputAuto) VoiceLanguages.AUTO_LABEL else VoiceLanguages.byCode(settings.voiceInputLanguage).label

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(PanelHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PanelHeader(
            title = "Language switch",
            subtitle = "$inputLabel → ${target.label}. Double-tap the mic button again to close.",
            onClose = { session.toggleVoiceLanguageSwitch() }
        )
        VoiceChipRow(label = "Input") {
            VoiceChip(VoiceLanguages.AUTO_LABEL, inputAuto) {
                session.setVoiceInputLanguage(VoiceLanguages.AUTO)
            }
            for (language in languages) {
                VoiceChip(language.label, !inputAuto && settings.voiceInputLanguage == language.code) {
                    session.setVoiceInputLanguage(language.code)
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = "Target", color = palette.muted, fontSize = 10.sp, modifier = Modifier.width(40.dp))
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (language in orderedTargets) {
                    val favourite = language.code in settings.voiceFavouriteTargets
                    VoiceChip(
                        label = if (favourite) "★ ${language.label}" else language.label,
                        selected = language.code == target.code
                    ) { session.setVoiceTargetLanguage(language.code) }
                }
            }
            val targetFavourite = target.code in settings.voiceFavouriteTargets
            VoiceChip(if (targetFavourite) "★" else "☆", targetFavourite) {
                session.toggleVoiceFavouriteTarget(target.code)
            }
        }
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.CenterStart) {
            Text(
                text = "Tap a language to use it for Live Voice. Hold the mic button to speak, release to finish.",
                color = palette.muted,
                fontSize = 12.sp
            )
        }
    }
}

/** Extra tools opened from the "..." icon in the toolbar. */
@Composable
fun MorePanel(session: NovaKeyboardSession, modifier: Modifier = Modifier) {
    val palette = LocalNovaPalette.current
    val actions: List<List<Pair<String, () -> Unit>>> = listOf(
        listOf(
            "AI Reply" to { session.runAiTool(AiTool.REPLY) },
            "Tone" to { session.openAiChooser(AiChooserKind.TONE) }
        ),
        listOf(
            "Grammar" to { session.runAiTool(AiTool.GRAMMAR) },
            "Rewrite" to { session.runAiTool(AiTool.REWRITE) }
        ),
        listOf(
            "Translate" to { session.openAiChooser(AiChooserKind.TRANSLATE) },
            "Settings" to { session.openNovaApp() }
        )
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(PanelHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PanelHeader(
            title = "More tools",
            subtitle = "AI writing tools, tones and app settings.",
            onClose = { session.closePanel() }
        )
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (row in actions) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for ((label, action) in row) {
                        ToolButton(label, Modifier.weight(1f)) { action() }
                    }
                }
            }
        }
        ActionButton("Back to keys", Modifier.fillMaxWidth(), primary = true) { session.closePanel() }
    }
}
