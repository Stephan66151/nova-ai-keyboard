package com.nova.aikeyboard.keyboard.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.aikeyboard.ai.AiTool
import com.nova.aikeyboard.ai.ToolGroup
import com.nova.aikeyboard.designsystem.theme.FluidColor
import com.nova.aikeyboard.designsystem.theme.FluidPalettes
import com.nova.aikeyboard.designsystem.theme.KeyboardTheme
import com.nova.aikeyboard.designsystem.theme.LocalKeyboardTheme
import com.nova.aikeyboard.designsystem.theme.LocalNovaPalette
import com.nova.aikeyboard.designsystem.theme.NovaPalette
import com.nova.aikeyboard.designsystem.theme.NovaPalettes
import com.nova.aikeyboard.keyboard.AiChooserKind
import com.nova.aikeyboard.keyboard.AiUiState
import com.nova.aikeyboard.keyboard.KeyboardController
import com.nova.aikeyboard.keyboard.KeyboardPanel
import com.nova.aikeyboard.keyboard.LayoutMode
import com.nova.aikeyboard.keyboard.NovaKeyboardSession
import com.nova.aikeyboard.keyboard.ShiftState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private val KeyGap = 6.dp
private const val HOLD_TO_SPEAK_DELAY_MS = 280L
private const val HOLD_TAP_IGNORE_MS = 900L
private const val REPEAT_START_DELAY_MS = 400L
private const val REPEAT_INTERVAL_MS = 55L
private const val SPACE_LABEL = "English (United States)"

/** Aurora colours for the hold-to-speak mic animation. */
private val AuroraSweepColors = listOf(
    Color(0xFF25D0FF),
    Color(0xFF7C5CFF),
    Color(0xFFFF5CC8),
    Color(0xFFFFD93D),
    Color(0xFF3ED598),
    Color(0xFF25D0FF)
)
private val AuroraWaveColors = listOf(
    Color(0xFF25D0FF),
    Color(0xFF7C5CFF),
    Color(0xFFFF5CC8),
    Color(0xFF3ED598)
)

/**
 * NOVA keyboard view: gradient AI icon toolbar, clean suggestions, number row,
 * dark rounded keys, purple action key and the bottom hide / language strip.
 */
@Composable
fun KeyboardScreen(session: NovaKeyboardSession, modifier: Modifier = Modifier) {
    val settings = session.settings
    val palette = remember(settings.theme, settings.customAccent, settings.keyOpacity, settings.fluidColor) {
        NovaPalettes.of(settings.theme, settings.customAccent, settings.keyOpacity, settings.fluidColor)
    }
    CompositionLocalProvider(
        LocalNovaPalette provides palette,
        LocalKeyboardTheme provides settings.theme,
        LocalKeyFeedback provides { session.onKeyFeedback() },
        LocalKeyMetrics provides KeyMetrics(settings.height.rowHeightDp.dp, settings.keyCornerRadiusDp.dp)
    ) {
        Box(modifier = modifier.fillMaxWidth()) {
            KeyboardBackground(
                theme = settings.theme,
                palette = palette,
                fluidColor = settings.fluidColor,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            ) {
            if (settings.showToolbar && session.panel != KeyboardPanel.EMOJI) {
                NovaToolbar(session)
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp),
                verticalArrangement = Arrangement.spacedBy(KeyGap)
            ) {
                if (session.voiceLanguageSwitchVisible) {
                    VoiceLanguageSwitchPanel(session)
                } else {
                    when (session.panel) {
                        KeyboardPanel.EMOJI -> EmojiPanel(session)
                        KeyboardPanel.CLIPBOARD -> ClipboardPanel(session)
                        KeyboardPanel.VOICE -> VoicePanel(session)
                        KeyboardPanel.AI -> AiPanel(session)
                        KeyboardPanel.MORE -> MorePanel(session)
                        KeyboardPanel.NONE -> {
                            if (settings.suggestionsEnabled && session.controller.layout == LayoutMode.LETTERS) {
                                SuggestionStrip(session)
                            }
                            Keys(session)
                        }
                    }
                }
            }
            BottomStrip(session)
            }
        }
    }
}

// ---------------------------------------------------------------- background

/** Draws the theme background behind the toolbar and keys. */
@Composable
private fun KeyboardBackground(
    theme: KeyboardTheme,
    palette: NovaPalette,
    fluidColor: FluidColor,
    modifier: Modifier = Modifier
) {
    when (theme) {
        KeyboardTheme.TYPEWRITER -> Canvas(modifier = modifier) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFF0E6CF), Color(0xFFE4D6B9), Color(0xFFD8C6A4))
                )
            )
            // Faint ruled paper lines.
            val step = 22.dp.toPx()
            var y = step
            while (y < size.height) {
                drawLine(
                    color = Color(0x144A3A28),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += step
            }
        }
        KeyboardTheme.FROSTED_GLASS -> Canvas(modifier = modifier) {
            drawRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFE9F1FF), Color(0xFFF3EAFF), Color(0xFFE3F7F1))
                )
            )
            softBlob(Color(0x998FC2FF), Offset(size.width * 0.14f, size.height * 0.18f), size.minDimension * 0.62f)
            softBlob(Color(0x99D8B8FF), Offset(size.width * 0.88f, size.height * 0.30f), size.minDimension * 0.58f)
            softBlob(Color(0x99FFC2DE), Offset(size.width * 0.55f, size.height * 0.95f), size.minDimension * 0.70f)
            softBlob(Color(0x9995F2D8), Offset(size.width * 0.12f, size.height * 0.90f), size.minDimension * 0.52f)
            // Milky frost layer.
            drawRect(Color(0x40FFFFFF))
        }
        KeyboardTheme.LIQUID_GLASS -> {
            val fluid = remember(fluidColor) { FluidPalettes.of(fluidColor) }
            val transition = rememberInfiniteTransition(label = "liquid")
            val t1 by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
                label = "liquidX"
            )
            val t2 by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(13000, easing = LinearEasing), RepeatMode.Reverse),
                label = "liquidY"
            )
            Canvas(modifier = modifier) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(fluid.background, lerp(fluid.background, Color.Black, 0.45f))
                    )
                )
                val unit = size.minDimension
                val blobs = fluid.blobs
                softBlob(
                    blobs[0].copy(alpha = 0.85f),
                    Offset(size.width * (0.15f + 0.30f * t1), size.height * (0.20f + 0.25f * t2)),
                    unit * (0.80f + 0.15f * t2)
                )
                softBlob(
                    blobs[1].copy(alpha = 0.80f),
                    Offset(size.width * (0.90f - 0.35f * t2), size.height * (0.15f + 0.35f * t1)),
                    unit * (0.75f + 0.15f * t1)
                )
                softBlob(
                    blobs[2].copy(alpha = 0.80f),
                    Offset(size.width * (0.25f + 0.45f * t2), size.height * (0.90f - 0.25f * t1)),
                    unit * (0.85f + 0.10f * t1)
                )
                softBlob(
                    blobs[3].copy(alpha = 0.70f),
                    Offset(size.width * (0.80f - 0.25f * t1), size.height * (0.82f - 0.25f * t2)),
                    unit * (0.70f + 0.15f * t2)
                )
                // Soft glass sheen over the fluid.
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0x14FFFFFF), Color.Transparent, Color(0x0AFFFFFF))
                    )
                )
            }
        }
        else -> Box(modifier = modifier.background(palette.background))
    }
}

private fun DrawScope.softBlob(color: Color, center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = 0f)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

// --------------------------------------------------------------------- toolbar

@Composable
private fun NovaToolbar(session: NovaKeyboardSession) {
    val palette = LocalNovaPalette.current
    val theme = LocalKeyboardTheme.current
    val chooserKind = (session.aiState as? AiUiState.Chooser)?.kind
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolbarSlot {
            GradientToolButton(
                colors = toolbarGradient(theme, palette, 0, listOf(Color(0xFF4F7DFF), Color(0xFF7B5CFF))),
                glyph = KeyboardGlyph.AI_A,
                description = "AI tools",
                active = session.panel == KeyboardPanel.AI && chooserKind == AiChooserKind.ALL
            ) { session.openAiChooser(AiChooserKind.ALL) }
        }
        ToolbarSlot {
            GradientToolButton(
                colors = toolbarGradient(theme, palette, 1, listOf(Color(0xFF9B7BFF), Color(0xFF6A5AE0))),
                glyph = KeyboardGlyph.SPARKLE,
                description = "Fix grammar",
                active = aiToolShown(session, AiTool.GRAMMAR)
            ) { session.runAiTool(AiTool.GRAMMAR) }
        }
        ToolbarSlot {
            GradientToolButton(
                colors = toolbarGradient(theme, palette, 2, listOf(Color(0xFF5F6FFF), Color(0xFF8B6CFF))),
                glyph = KeyboardGlyph.SWIRL,
                description = "Rewrite",
                active = aiToolShown(session, AiTool.REWRITE)
            ) { session.runAiTool(AiTool.REWRITE) }
        }
        ToolbarSlot {
            GradientToolButton(
                colors = toolbarGradient(theme, palette, 3, listOf(Color(0xFF8B6CFF), Color(0xFF5B7CFF))),
                glyph = KeyboardGlyph.TRANSLATE,
                description = "Translate",
                active = session.panel == KeyboardPanel.AI &&
                    (chooserKind == AiChooserKind.TRANSLATE || aiGroupShown(session, ToolGroup.TRANSLATE))
            ) { session.openAiChooser(AiChooserKind.TRANSLATE) }
        }
        Box(modifier = Modifier.width(1.dp).height(22.dp).background(palette.keyBorder))
        ToolbarSlot {
            GlyphToolButton(
                glyph = KeyboardGlyph.SMILEY,
                description = "Emoji",
                active = session.panel == KeyboardPanel.EMOJI
            ) { session.togglePanel(KeyboardPanel.EMOJI) }
        }
        ToolbarSlot {
            GlyphToolButton(
                glyph = KeyboardGlyph.CLIPBOARD,
                description = "Clipboard",
                active = session.panel == KeyboardPanel.CLIPBOARD
            ) { session.togglePanel(KeyboardPanel.CLIPBOARD) }
        }
        ToolbarSlot {
            GlyphToolButton(
                glyph = KeyboardGlyph.MORE,
                description = "More tools",
                active = session.panel == KeyboardPanel.MORE
            ) { session.openPanel(KeyboardPanel.MORE) }
        }
        ToolbarSlot {
            VoiceToolButton(session)
        }
    }
}

private fun toolbarGradient(
    theme: KeyboardTheme,
    palette: NovaPalette,
    slot: Int,
    default: List<Color>
): List<Color> = when (theme) {
    KeyboardTheme.TYPEWRITER,
    KeyboardTheme.FROSTED_GLASS,
    KeyboardTheme.LIQUID_GLASS -> when (slot % 4) {
        0 -> listOf(palette.accent, palette.accentBlue)
        1 -> listOf(palette.accentLight, palette.accent)
        2 -> listOf(palette.accent, palette.accentLight)
        else -> listOf(palette.accentBlue, palette.accent)
    }
    else -> default
}

/**
 * Mic button: tap opens Live Voice, hold speaks while held, double tap opens
 * or closes the language switch panel.
 */
@Composable
private fun VoiceToolButton(session: NovaKeyboardSession) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val active = session.panel == KeyboardPanel.VOICE || session.voiceLanguageSwitchVisible
    val speaking = session.holdToSpeakActive
    val latestSession by rememberUpdatedState(session)
    Box(
        modifier = Modifier
            .size(38.dp)
            .semantics {
                contentDescription = "Voice typing. Tap to open, hold to speak, double tap to switch language."
            }
            .pointerInput(Unit) {
                var lastHoldEndedAt = 0L
                val clock = { android.os.SystemClock.uptimeMillis() }
                detectTapGestures(
                    onPress = {
                        coroutineScope {
                            val holdJob = launch {
                                delay(HOLD_TO_SPEAK_DELAY_MS)
                                feedback()
                                latestSession.startHoldToSpeak()
                            }
                            tryAwaitRelease()
                            if (latestSession.holdToSpeakActive || latestSession.liveVoiceActive && holdJob.isCompleted) {
                                latestSession.endHoldToSpeak()
                                lastHoldEndedAt = clock()
                            } else {
                                holdJob.cancel()
                            }
                        }
                    },
                    onTap = {
                        // A hold-to-speak release also reports a tap. Ignore it.
                        if (clock() - lastHoldEndedAt > HOLD_TAP_IGNORE_MS) {
                            feedback()
                            latestSession.togglePanel(KeyboardPanel.VOICE)
                        }
                    },
                    onDoubleTap = {
                        lastHoldEndedAt = 0L
                        feedback()
                        latestSession.toggleVoiceLanguageSwitch()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (speaking) {
            val wavePhase = rememberHoldWavePhase()
            HoldToSpeakAurora(wavePhase = wavePhase, modifier = Modifier.matchParentSize())
            val bobDp = (sin(wavePhase * 2f * PI.toFloat()) * 1.4f)
            val sway = (sin(wavePhase * 2f * PI.toFloat() + PI.toFloat() / 2f) * 6f)
            NovaGlyph(
                glyph = KeyboardGlyph.MIC,
                color = Color.White,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        translationY = bobDp.dp.toPx()
                        rotationZ = sway
                    }
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) palette.accent else Color.Transparent)
            )
            NovaGlyph(
                glyph = KeyboardGlyph.MIC,
                color = if (active) palette.accentLight else palette.keyText,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/** 0 to 1 phase that repeats while the mic button is held. */
@Composable
private fun rememberHoldWavePhase(): Float {
    val transition = rememberInfiniteTransition(label = "holdWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "holdWavePhase"
    )
    return phase
}

/**
 * Hold-to-speak mic effect: a spinning multi-colour aurora disc around the mic,
 * pulsing sound-wave rings that travel outward, and a small wavy sound line.
 */
@Composable
private fun HoldToSpeakAurora(wavePhase: Float, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "auroraSpin"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "auroraPulse"
    )
    Canvas(modifier = modifier) {
        val c = center
        val half = size.minDimension / 2f
        // Two sound-wave rings travel outward and fade.
        for (i in 0 until 2) {
            val progress = (wavePhase + i * 0.5f) % 1f
            val ringRadius = half * (0.80f + 0.32f * progress)
            drawCircle(
                color = AuroraWaveColors[(i * 2) % AuroraWaveColors.size].copy(alpha = (1f - progress) * 0.75f),
                radius = ringRadius,
                center = c,
                style = Stroke(width = half * 0.11f)
            )
        }
        // Rotating aurora disc.
        val r = half * 0.86f * pulse
        rotate(degrees = spin, pivot = c) {
            drawCircle(
                brush = Brush.sweepGradient(colors = AuroraSweepColors, center = c),
                radius = r,
                center = c
            )
        }
        // Glass highlight and rim.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66FFFFFF), Color.Transparent),
                center = Offset(c.x - r * 0.35f, c.y - r * 0.45f),
                radius = r * 1.15f
            ),
            radius = r,
            center = c
        )
        drawCircle(
            color = Color(0x40FFFFFF),
            radius = r,
            center = c,
            style = Stroke(width = half * 0.07f)
        )
        // Small wavy sound line under the mic.
        val waveCenterY = c.y + r * 0.68f
        val waveHalfWidth = r * 0.50f
        val path = Path()
        val steps = 18
        for (step in 0..steps) {
            val fraction = step / steps.toFloat()
            val x = c.x - waveHalfWidth + waveHalfWidth * 2f * fraction
            val y = waveCenterY + sin(fraction * 2f * PI.toFloat() + wavePhase * 2f * PI.toFloat()) * r * 0.09f
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = Color(0xF2FFFFFF),
            style = Stroke(width = half * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun RowScope.ToolbarSlot(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun GradientToolButton(
    colors: List<Color>,
    glyph: KeyboardGlyph,
    description: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .then(if (active) Modifier.border(1.5.dp, Color.White, shape) else Modifier)
            .semantics { contentDescription = description }
            .clickable(interactionSource = interaction, indication = null) {
                feedback()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        NovaGlyph(
            glyph = glyph,
            color = Color.White,
            modifier = Modifier.size(if (glyph == KeyboardGlyph.AI_A || glyph == KeyboardGlyph.TRANSLATE) 22.dp else 19.dp)
        )
        if (active) {
            // Small underline dot confirms that this tool is open.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .width(10.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun GlyphToolButton(
    glyph: KeyboardGlyph,
    description: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .semantics { contentDescription = description }
            .clickable(interactionSource = interaction, indication = null) {
                feedback()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        NovaGlyph(
            glyph = glyph,
            color = if (active) palette.accentLight else palette.keyText,
            modifier = Modifier.size(24.dp)
        )
    }
}

private fun aiToolShown(session: NovaKeyboardSession, tool: AiTool): Boolean = when (val state = session.aiState) {
    is AiUiState.Loading -> state.tool == tool
    is AiUiState.Result -> state.tool == tool
    is AiUiState.Error -> state.tool == tool
    else -> false
}

private fun aiGroupShown(session: NovaKeyboardSession, group: ToolGroup): Boolean = when (val state = session.aiState) {
    is AiUiState.Loading -> state.tool.group == group
    is AiUiState.Result -> state.tool.group == group
    is AiUiState.Error -> state.tool?.group == group
    else -> false
}

// ------------------------------------------------------------------ suggestion

@Composable
private fun SuggestionStrip(session: NovaKeyboardSession) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val suggestions = session.controller.suggestions
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (suggestion in suggestions.take(3)) {
            val interaction = remember(suggestion) { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { contentDescription = "Suggest ${suggestion.word}" }
                    .clickable(interactionSource = interaction, indication = null) {
                        feedback()
                        session.controller.onSuggestion(suggestion)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = suggestion.word,
                    color = palette.keyText,
                    fontSize = 16.sp,
                    fontFamily = if (LocalKeyboardTheme.current == KeyboardTheme.TYPEWRITER) FontFamily.Monospace else null,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ----------------------------------------------------------------------- keys

@Composable
private fun Keys(session: NovaKeyboardSession) {
    when (session.controller.layout) {
        LayoutMode.LETTERS -> LettersLayout(session)
        LayoutMode.NUMBERS -> NumbersLayout(session.controller)
        LayoutMode.SYMBOLS -> SymbolsLayout(session.controller)
    }
}

@Composable
private fun LettersLayout(session: NovaKeyboardSession) {
    val controller = session.controller
    NumberRow(controller)
    KeyRow {
        for (letter in "qwertyuiop") LetterKey(letter, controller)
    }
    KeyRow(modifier = Modifier.padding(horizontal = 14.dp)) {
        for (letter in "asdfghjkl") LetterKey(letter, controller)
    }
    KeyRow {
        ShiftKey(controller)
        for (letter in "zxcvbnm") LetterKey(letter, controller)
        BackspaceKey(controller)
    }
    KeyRow {
        LayoutKey("?123", "Numbers and symbols", Modifier.weight(1.5f)) {
            controller.onLayoutChange(LayoutMode.NUMBERS)
        }
        PunctuationKey(",", Modifier.weight(0.9f)) { controller.onComma() }
        EmojiKey(session, Modifier.weight(1f))
        SpaceKey(controller, Modifier.weight(4.3f))
        PunctuationKey(".", Modifier.weight(0.9f)) { controller.onPeriod() }
        ActionKey(controller, Modifier.weight(1.7f))
    }
}

@Composable
private fun NumberRow(controller: KeyboardController) {
    val palette = LocalNovaPalette.current
    KeyRow {
        for (digit in "1234567890") {
            val value = digit.toString()
            KeyCap(
                modifier = Modifier.weight(1f),
                contentDescription = value,
                onClick = { controller.onSymbol(value) }
            ) {
                KeyText(text = value, fontSize = 19.sp)
            }
        }
    }
}

@Composable
private fun NumbersLayout(controller: KeyboardController) {
    KeyRow {
        for (digit in "1234567890") {
            SymbolKey(digit.toString(), Modifier.weight(1f), controller)
        }
    }
    KeyRow {
        for (symbol in listOf("(", ")", "-", "/", ":", ";", "@", "&", "\"", ".")) {
            SymbolKey(symbol, Modifier.weight(1f), controller)
        }
    }
    KeyRow {
        LayoutKey("=\\<", "Symbols", Modifier.weight(1.5f)) {
            controller.onLayoutChange(LayoutMode.SYMBOLS)
        }
        for (symbol in listOf("$", "₹", "€", "?", "!", "'")) {
            SymbolKey(symbol, Modifier.weight(1f), controller)
        }
        BackspaceKey(controller)
    }
    AlphabetBottomRow(controller)
}

@Composable
private fun SymbolsLayout(controller: KeyboardController) {
    KeyRow {
        for (symbol in listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=")) {
            SymbolKey(symbol, Modifier.weight(1f), controller)
        }
    }
    KeyRow {
        for (symbol in listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•")) {
            SymbolKey(symbol, Modifier.weight(1f), controller)
        }
    }
    KeyRow {
        LayoutKey("123", "Numbers", Modifier.weight(1.5f)) {
            controller.onLayoutChange(LayoutMode.NUMBERS)
        }
        for (symbol in listOf("@", ":", "\"", "-", "/", "'")) {
            SymbolKey(symbol, Modifier.weight(1f), controller)
        }
        BackspaceKey(controller)
    }
    AlphabetBottomRow(controller)
}

@Composable
private fun AlphabetBottomRow(controller: KeyboardController) {
    KeyRow {
        LayoutKey("ABC", "Letters", Modifier.weight(1.3f)) {
            controller.onLayoutChange(LayoutMode.LETTERS)
        }
        SpaceKey(controller, Modifier.weight(5.4f))
        ActionKey(controller, Modifier.weight(1.4f))
    }
}

@Composable
private fun KeyRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(KeyGap),
        content = content
    )
}

@Composable
private fun KeyCap(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onRepeat: (() -> Unit)? = null,
    brush: Brush? = null,
    pressedBrush: Brush? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalNovaPalette.current
    val theme = LocalKeyboardTheme.current
    val metrics = LocalKeyMetrics.current
    val feedback = LocalKeyFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentOnRepeat by rememberUpdatedState(onRepeat)
    val shape = RoundedCornerShape(metrics.cornerRadius)
    val normalBrush = brush ?: when (theme) {
        KeyboardTheme.TYPEWRITER -> Brush.verticalGradient(listOf(palette.keyCap, palette.keyCapSpecial))
        KeyboardTheme.FROSTED_GLASS -> Brush.verticalGradient(
            listOf(palette.keyCap, palette.keyCap.copy(alpha = palette.keyCap.alpha * 0.72f))
        )
        KeyboardTheme.LIQUID_GLASS -> Brush.verticalGradient(
            listOf(palette.keyCap, palette.keyCap.copy(alpha = palette.keyCap.alpha * 0.45f))
        )
        else -> SolidColor(palette.keyCap)
    }
    val activeBrush = pressedBrush ?: SolidColor(palette.keyPressed)
    val keyBorderModifier = when (theme) {
        KeyboardTheme.TYPEWRITER -> Modifier.border(1.25.dp, palette.keyBorder, shape)
        KeyboardTheme.FROSTED_GLASS -> Modifier.border(1.dp, Color.White.copy(alpha = 0.85f), shape)
        KeyboardTheme.LIQUID_GLASS -> Modifier.border(1.dp, Color.White.copy(alpha = 0.38f), shape)
        else -> Modifier
    }
    val keyShadowModifier = if (theme == KeyboardTheme.TYPEWRITER) {
        Modifier.shadow(
            elevation = if (pressed) 0.dp else 2.dp,
            shape = shape,
            clip = false,
            ambientColor = Color(0x554A3A28),
            spotColor = Color(0x554A3A28)
        )
    } else {
        Modifier
    }

    // While the key is held, an optional action repeats until the finger lifts.
    LaunchedEffect(pressed) {
        if (pressed && currentOnRepeat != null) {
            delay(REPEAT_START_DELAY_MS)
            while (true) {
                currentOnRepeat?.invoke()
                delay(REPEAT_INTERVAL_MS)
            }
        }
    }

    Box(
        modifier = modifier
            .then(keyShadowModifier)
            .offset(y = if (pressed && theme == KeyboardTheme.TYPEWRITER) 1.dp else 0.dp)
            .height(metrics.rowHeight)
            .clip(shape)
            .background(brush = if (pressed) activeBrush else normalBrush)
            .then(keyBorderModifier)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {
                        feedback()
                        currentOnClick()
                    },
                    onLongPress = {
                        currentOnLongClick?.let { longAction ->
                            feedback()
                            longAction()
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun RowScope.LetterKey(letter: Char, controller: KeyboardController) {
    val palette = LocalNovaPalette.current
    KeyCap(
        modifier = Modifier.weight(1f),
        contentDescription = letter.uppercaseChar().toString(),
        onClick = { controller.onLetter(letter) }
    ) {
        KeyText(text = letter.uppercaseChar().toString(), fontSize = 20.sp)
    }
}

@Composable
private fun RowScope.SymbolKey(symbol: String, modifier: Modifier = Modifier, controller: KeyboardController) {
    val palette = LocalNovaPalette.current
    KeyCap(
        modifier = modifier,
        contentDescription = symbol,
        onClick = { controller.onSymbol(symbol) }
    ) {
        KeyText(text = symbol, fontSize = 19.sp)
    }
}

@Composable
private fun RowScope.ShiftKey(controller: KeyboardController) {
    val palette = LocalNovaPalette.current
    val state = controller.shiftState
    val active = state != ShiftState.OFF
    KeyCap(
        modifier = Modifier.weight(1.4f),
        contentDescription = when (state) {
            ShiftState.OFF -> "Shift"
            ShiftState.ON -> "Shift on"
            ShiftState.CAPS_LOCK -> "Caps lock on"
        },
        onClick = { controller.onShiftTap() },
        onLongClick = { controller.onShiftLongPress() },
        brush = SolidColor(if (active) palette.accent else palette.keyCap),
        pressedBrush = SolidColor(if (active) palette.accent.copy(alpha = 0.8f) else palette.keyPressed)
    ) {
        NovaGlyph(
            glyph = KeyboardGlyph.SHIFT,
            color = Color.White,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
private fun RowScope.BackspaceKey(controller: KeyboardController) {
    val palette = LocalNovaPalette.current
    KeyCap(
        modifier = Modifier.weight(1.4f),
        contentDescription = "Backspace",
        onClick = { controller.onBackspace() },
        onRepeat = { controller.onBackspace() }
    ) {
        NovaGlyph(
            glyph = KeyboardGlyph.BACKSPACE,
            color = palette.keyText,
            modifier = Modifier.size(25.dp)
        )
    }
}

@Composable
private fun PunctuationKey(symbol: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalNovaPalette.current
    KeyCap(modifier = modifier, contentDescription = symbol, onClick = onClick) {
        KeyText(text = symbol, fontSize = 21.sp)
    }
}

@Composable
private fun LayoutKey(
    label: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalNovaPalette.current
    KeyCap(modifier = modifier, contentDescription = description, onClick = onClick) {
        KeyText(text = label, fontSize = 15.sp)
    }
}

@Composable
private fun EmojiKey(session: NovaKeyboardSession, modifier: Modifier = Modifier) {
    val palette = LocalNovaPalette.current
    KeyCap(
        modifier = modifier,
        contentDescription = "Emoji",
        onClick = { session.togglePanel(KeyboardPanel.EMOJI) }
    ) {
        NovaGlyph(
            glyph = KeyboardGlyph.SMILEY,
            color = palette.keyText,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
private fun SpaceKey(controller: KeyboardController, modifier: Modifier = Modifier) {
    val palette = LocalNovaPalette.current
    val label = if (LocalKeyboardTheme.current == KeyboardTheme.TYPEWRITER) "SPACE" else SPACE_LABEL
    KeyCap(
        modifier = modifier,
        contentDescription = "Space",
        onClick = { controller.onSpace() }
    ) {
        KeyText(text = label, fontSize = 14.sp)
    }
}

/** Key label: monospaced ink text in the Typewriter theme, normal font in other themes. */
@Composable
private fun KeyText(text: String, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val palette = LocalNovaPalette.current
    val typewriter = LocalKeyboardTheme.current == KeyboardTheme.TYPEWRITER
    Text(
        text = text,
        color = palette.keyText,
        fontSize = fontSize,
        fontFamily = if (typewriter) FontFamily.Monospace else null,
        fontWeight = if (typewriter) FontWeight.Bold else FontWeight.Normal,
        letterSpacing = if (typewriter) 0.6.sp else TextUnit.Unspecified,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun ActionKey(controller: KeyboardController, modifier: Modifier = Modifier) {
    val palette = LocalNovaPalette.current
    val theme = LocalKeyboardTheme.current
    val search = controller.isSearchAction
    val fancy = theme == KeyboardTheme.TYPEWRITER ||
        theme == KeyboardTheme.FROSTED_GLASS ||
        theme == KeyboardTheme.LIQUID_GLASS
    KeyCap(
        modifier = modifier,
        contentDescription = if (search) "Search" else "Enter",
        onClick = { controller.onEnter() },
        brush = if (fancy) Brush.horizontalGradient(listOf(palette.accent, palette.accentBlue)) else SolidColor(palette.accent),
        pressedBrush = SolidColor(palette.accent.copy(alpha = 0.8f))
    ) {
        NovaGlyph(
            glyph = if (search) KeyboardGlyph.SEARCH else KeyboardGlyph.ENTER,
            color = Color.White,
            modifier = Modifier.size(if (search) 25.dp else 23.dp)
        )
    }
}

// ---------------------------------------------------------------- bottom strip

@Composable
private fun BottomStrip(session: NovaKeyboardSession) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val hideInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(30.dp)
                .semantics { contentDescription = "Hide keyboard" }
                .clickable(interactionSource = hideInteraction, indication = null) {
                    feedback()
                    session.hideKeyboard()
                },
            contentAlignment = Alignment.Center
        ) {
            NovaGlyph(
                glyph = KeyboardGlyph.CHEVRON_DOWN,
                color = palette.keyText,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
