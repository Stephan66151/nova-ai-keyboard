package com.nova.aikeyboard.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.aikeyboard.ai.AiTool
import com.nova.aikeyboard.ai.ToolGroup
import com.nova.aikeyboard.designsystem.theme.LocalNovaPalette
import com.nova.aikeyboard.keyboard.AiChooserKind
import com.nova.aikeyboard.keyboard.AiUiState
import com.nova.aikeyboard.keyboard.NovaKeyboardSession
import com.nova.aikeyboard.voice.VoiceLanguages

@Composable
fun AiPanel(session: NovaKeyboardSession, modifier: Modifier = Modifier) {
    val palette = LocalNovaPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(PanelHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (val state = session.aiState) {
            AiUiState.Idle -> PanelHeader("NOVA AI", onClose = { session.closePanel() })
            is AiUiState.Chooser -> ChooserContent(session, state)
            is AiUiState.Loading -> LoadingContent(session, state)
            is AiUiState.Error -> ErrorContent(session, state)
            is AiUiState.Result -> ResultContent(session, state)
        }
    }
}

@Composable
private fun ColumnScope.ChooserContent(session: NovaKeyboardSession, state: AiUiState.Chooser) {
    val palette = LocalNovaPalette.current
    val title = when (state.kind) {
        AiChooserKind.ALL -> "NOVA AI"
        AiChooserKind.TONE -> "Tone"
        AiChooserKind.TRANSLATE -> "Translate"
    }
    val subtitle = when (state.kind) {
        AiChooserKind.ALL -> "Pick a tool. NOVA uses your selected text first, otherwise the whole field."
        AiChooserKind.TONE -> "Pick a tone. NOVA rewrites your text in that tone."
        AiChooserKind.TRANSLATE -> "Tanglish, Tamil and 40+ world languages. Pick a direction, or choose any target language below."
    }
    val sections: List<Pair<String, List<AiTool>>> = when (state.kind) {
        AiChooserKind.ALL -> listOf(
            "Writing" to AiTool.entries.filter { it.group == ToolGroup.WRITE || it.group == ToolGroup.REPLY },
            "Tone" to AiTool.entries.filter { it.group == ToolGroup.TONE },
            "Translate (40+ languages)" to AiTool.entries.filter { it.group == ToolGroup.TRANSLATE }
        )
        AiChooserKind.TONE -> listOf("Tone" to AiTool.entries.filter { it.group == ToolGroup.TONE })
        AiChooserKind.TRANSLATE -> listOf("Quick translate" to AiTool.entries.filter { it.group == ToolGroup.TRANSLATE })
    }
    val targetLanguage = VoiceLanguages.byCode(session.settings.translateTargetLanguage)
    Column(
        modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PanelHeader(title, subtitle, onClose = { session.closePanel() })
        for ((sectionTitle, tools) in sections) {
            Text(
                text = sectionTitle,
                color = palette.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
            for (row in tools.chunked(3)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (tool in row) {
                        ToolButton(tool.label, Modifier.weight(1f)) { session.runAiTool(tool) }
                    }
                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
        if (state.kind == AiChooserKind.TRANSLATE) {
            Text(
                text = "Translate to any language",
                color = palette.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (language in VoiceLanguages.all) {
                    ToolButton(
                        label = language.label,
                        modifier = Modifier.width(112.dp),
                        selected = language.code == targetLanguage.code
                    ) { session.setTranslateTargetLanguage(language.code) }
                }
            }
            ActionButton(
                text = "Translate to ${targetLanguage.label}",
                modifier = Modifier.fillMaxWidth(),
                primary = true
            ) { session.runAiTool(AiTool.TRANSLATE_TO) }
        }
    }
}

@Composable
private fun ColumnScope.LoadingContent(session: NovaKeyboardSession, state: AiUiState.Loading) {
    val palette = LocalNovaPalette.current
    PanelHeader(
        title = session.aiToolTitle(state.tool),
        subtitle = if (state.wholeField) "Using the whole field" else "Using your selected text",
        onClose = { session.cancelAi() }
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = palette.accent,
            strokeWidth = 2.5.dp
        )
        Text(text = "Working on your text...", color = palette.keyText, fontSize = 14.sp)
    }
    Text(
        text = "Text sent: ${state.source.take(180)}",
        color = palette.muted,
        fontSize = 12.sp,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
    )
    Box(modifier = Modifier.fillMaxWidth().weight(1f))
    ActionButton("Cancel", Modifier.fillMaxWidth()) { session.cancelAi() }
}

@Composable
private fun ColumnScope.ErrorContent(session: NovaKeyboardSession, state: AiUiState.Error) {
    val palette = LocalNovaPalette.current
    PanelHeader(
        title = state.tool?.let { session.aiToolTitle(it) } ?: "NOVA AI",
        onClose = { session.closePanel() }
    )
    Box(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = state.message,
            color = palette.error,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (state.tool != null) {
            ActionButton("Try again", Modifier.weight(1f), primary = true) { session.retryAi() }
        }
        ActionButton("Close", Modifier.weight(1f)) { session.closePanel() }
    }
}

@Composable
private fun ColumnScope.ResultContent(session: NovaKeyboardSession, state: AiUiState.Result) {
    val palette = LocalNovaPalette.current
    PanelHeader(
        title = session.aiToolTitle(state.tool),
        subtitle = if (state.wholeField) "Result for the whole field" else "Result for your selected text",
        onClose = { session.rejectAiResult() }
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(10.dp))
            .background(palette.keyCap)
            .padding(10.dp)
    ) {
        Text(text = state.output, color = palette.keyText, fontSize = 14.sp, lineHeight = 20.sp)
    }
    Text(
        text = "Insert puts this text into your field. You can edit it there.",
        color = palette.muted,
        fontSize = 11.sp
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionButton("Reject", Modifier.weight(1f)) { session.rejectAiResult() }
        ActionButton("Insert", Modifier.weight(1f), primary = true) {
            session.acceptAiResult(state.output)
        }
    }
}
