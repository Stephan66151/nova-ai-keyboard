package com.nova.aikeyboard.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.aikeyboard.designsystem.theme.LocalNovaPalette

internal val PanelHeight = 300.dp

internal data class KeyMetrics(val rowHeight: Dp, val cornerRadius: Dp)

internal val LocalKeyMetrics = staticCompositionLocalOf { KeyMetrics(42.dp, 9.dp) }

/** Plays haptics and key sound for a key tap. Set by KeyboardScreen. */
internal val LocalKeyFeedback = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
internal fun PanelHeader(title: String, subtitle: String? = null, onClose: () -> Unit) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.keyText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = palette.muted,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        val shape = RoundedCornerShape(9.dp)
        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(shape)
                .background(palette.keyCapSpecial)
                .border(1.dp, palette.keyBorder, shape)
                .semantics { contentDescription = "Close panel" }
                .clickable(interactionSource = interaction, indication = null) {
                    feedback()
                    onClose()
                },
            contentAlignment = Alignment.Center
        ) {
            Text(text = "✕", color = palette.keyText, fontSize = 14.sp)
        }
    }
}

@Composable
internal fun ActionButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(11.dp)
    val background = if (primary) palette.accent else palette.keyCapSpecial
    val foreground = if (primary) Color.White else palette.keyText
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(if (enabled) background else background.copy(alpha = 0.4f))
            .border(1.dp, palette.keyBorder, shape)
            .then(
                if (enabled) {
                    Modifier.clickable(interactionSource = interaction, indication = null) {
                        feedback()
                        onClick()
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) foreground else foreground.copy(alpha = 0.55f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun SelectChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(if (selected) palette.accent else palette.keyCap)
            .border(1.dp, if (selected) palette.accentLight else palette.keyBorder, shape)
            .clickable(interactionSource = interaction, indication = null) {
                feedback()
                onClick()
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else palette.keyText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ToolButton(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(if (selected) palette.accent else palette.keyCap)
            .border(1.dp, if (selected) palette.accentLight else palette.keyBorder, shape)
            .clickable(interactionSource = interaction, indication = null) {
                feedback()
                onClick()
            }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else palette.keyText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
