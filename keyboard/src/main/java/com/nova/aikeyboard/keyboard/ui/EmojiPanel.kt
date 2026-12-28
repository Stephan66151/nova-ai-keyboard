package com.nova.aikeyboard.keyboard.ui

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.aikeyboard.data.EmojiStyle
import com.nova.aikeyboard.data.EmojiUsage
import com.nova.aikeyboard.designsystem.theme.LocalNovaPalette
import com.nova.aikeyboard.emoji.Emoji
import com.nova.aikeyboard.emoji.EmojiCatalog
import com.nova.aikeyboard.emoji.EmojiCategory
import com.nova.aikeyboard.keyboard.NovaKeyboardSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Loads the bundled iOS 26.4 emoji font (Apple MFFM Color Emoji, from the
 * iOS Emoji Magisk module v26.4 by Keinta15) and checks which emoji it can draw.
 * The font covers 3,944 of the 3,963 catalog emoji. Missing emoji use the
 * phone font.
 */
class IosEmojiFont(context: Context) {
    private val typeface: Typeface? = runCatching {
        Typeface.createFromAsset(context.applicationContext.assets, FONT_PATH)
    }.getOrNull()
    private val iosPaint = typeface?.let { face -> Paint().apply { typeface = face } }
    private val systemPaint = Paint().apply { typeface = Typeface.DEFAULT }

    /** Compose font family for the iOS emoji font, or null when the asset is missing. */
    val family: FontFamily? = typeface?.let { FontFamily(it) }

    /** True when the bundled iOS font itself has a glyph for [value]. */
    fun hasIosGlyph(value: String): Boolean = iosPaint?.hasGlyph(value) == true

    /** True when the phone's system emoji font has a glyph for [value]. */
    fun hasSystemGlyph(value: String): Boolean = systemPaint.hasGlyph(value)

    /** True when the iOS font or the phone font can draw [value]. */
    fun canDraw(value: String): Boolean = hasIosGlyph(value) || hasSystemGlyph(value)

    private companion object {
        const val FONT_PATH = "fonts/ios_emoji.ttf"
    }
}

private data class EmojiSection(
    val key: String,
    val title: String,
    val symbol: String,
    val emojis: List<Emoji>
)

private sealed interface EmojiGridItem {
    data class Header(val sectionKey: String, val title: String) : EmojiGridItem
    data class Cell(val sectionKey: String, val emoji: Emoji) : EmojiGridItem
}

/**
 * Emoji keyboard in iOS 26.4 style or system style. One long grid shows every
 * category with section headers. The bottom category bar jumps to a section.
 * Hold an emoji to pick a skin tone. The search field opens the built-in search
 * keypad.
 */
@Composable
fun EmojiPanel(
    session: NovaKeyboardSession,
    modifier: Modifier = Modifier,
    height: Dp = PanelHeight
) {
    val palette = LocalNovaPalette.current
    val usage = session.emojiUsage
    val iosMode = session.settings.emojiStyle == EmojiStyle.IOS
    val context = LocalContext.current
    val iosFont = remember(context) { IosEmojiFont(context) }
    var query by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var toneEmoji by remember { mutableStateOf<Emoji?>(null) }

    // iOS mode draws with the bundled iOS emoji font and falls back to the phone
    // font. System mode uses the phone font. Hide emoji that neither can draw,
    // so no broken boxes appear.
    val visible = remember(iosMode, iosFont) {
        { emoji: Emoji ->
            if (iosMode) iosFont.canDraw(emoji.value) else iosFont.hasSystemGlyph(emoji.value)
        }
    }
    val sections = remember(usage.recent, visible) { buildSections(usage, visible) }
    val starts = remember(sections) { sectionStarts(sections) }
    val gridItems = remember(sections) { buildGridItems(sections) }
    val searchResults = remember(query, visible) {
        EmojiCatalog.search(query).filter(visible)
    }

    val gridState = rememberLazyGridState()
    val activeKey by remember(sections, starts, gridState) {
        derivedStateOf {
            val first = gridState.firstVisibleItemIndex
            sections.lastOrNull { (starts[it.key] ?: 0) <= first }?.key
                ?: sections.firstOrNull()?.key.orEmpty()
        }
    }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(palette.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EmojiSearchBox(query, Modifier.weight(1f)) {
                toneEmoji = null
                searchActive = true
            }
            if (query.isNotEmpty()) {
                PanelIconButton("✕", "Clear search") {
                    query = ""
                    searchActive = false
                }
            }
        }

        if (searchActive) {
            if (query.isNotBlank()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    EmojiSearchResults(
                        emojis = searchResults,
                        query = query,
                        skinTone = usage.skinTone,
                        useIosFont = iosMode,
                        iosFont = iosFont,
                        onEmojiClick = { session.insertEmoji(it) },
                        onEmojiLongClick = { if (it.skinTone) toneEmoji = it }
                    )
                    val pending = toneEmoji
                    if (pending != null) {
                        TonePickerPopup(
                            emoji = pending,
                            useIosFont = iosMode,
                            iosFont = iosFont,
                            onSelect = { index ->
                                session.insertEmoji(pending, index)
                                session.setEmojiSkinTone(index)
                                toneEmoji = null
                            },
                            onDismiss = { toneEmoji = null }
                        )
                    }
                }
            }
            EmojiSearchKeypad(
                query = query,
                recentSearches = usage.searches,
                onQueryChange = { query = it },
                onDone = {
                    if (query.isNotBlank()) session.recordEmojiSearch(query)
                    searchActive = false
                },
                onCancel = {
                    query = ""
                    searchActive = false
                },
                modifier = Modifier.weight(1f, fill = query.isBlank())
            )
        } else if (query.isNotBlank()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                EmojiSearchResults(
                    emojis = searchResults,
                    query = query,
                    skinTone = usage.skinTone,
                    useIosFont = iosMode,
                    iosFont = iosFont,
                    onEmojiClick = { session.insertEmoji(it) },
                    onEmojiLongClick = { if (it.skinTone) toneEmoji = it }
                )
                val pending = toneEmoji
                if (pending != null) {
                    TonePickerPopup(
                        emoji = pending,
                        useIosFont = iosMode,
                        iosFont = iosFont,
                        onSelect = { index ->
                            session.insertEmoji(pending, index)
                            session.setEmojiSkinTone(index)
                            toneEmoji = null
                        },
                        onDismiss = { toneEmoji = null }
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    state = gridState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    items(
                        items = gridItems,
                        key = { item ->
                            when (item) {
                                is EmojiGridItem.Header -> "h:${item.sectionKey}"
                                is EmojiGridItem.Cell -> "e:${item.sectionKey}:${item.emoji.value}"
                            }
                        },
                        span = { item ->
                            if (item is EmojiGridItem.Header) {
                                GridItemSpan(maxLineSpan)
                            } else {
                                GridItemSpan(1)
                            }
                        }
                    ) { item ->
                        when (item) {
                            is EmojiGridItem.Header -> EmojiSectionHeader(item.title)
                            is EmojiGridItem.Cell -> EmojiCell(
                                emoji = item.emoji,
                                shown = shownEmoji(item.emoji, usage.skinTone),
                                useIosFont = iosMode,
                                iosFont = iosFont,
                                onClick = {
                                    toneEmoji = null
                                    session.insertEmoji(item.emoji)
                                },
                                onLongClick = {
                                    if (item.emoji.skinTone) toneEmoji = item.emoji
                                }
                            )
                        }
                    }
                }
                val pending = toneEmoji
                if (pending != null) {
                    TonePickerPopup(
                        emoji = pending,
                        useIosFont = iosMode,
                        iosFont = iosFont,
                        onSelect = { index ->
                            session.insertEmoji(pending, index)
                            session.setEmojiSkinTone(index)
                            toneEmoji = null
                        },
                        onDismiss = { toneEmoji = null }
                    )
                }
            }
            EmojiBottomBar(
                activeKey = activeKey,
                onSelectCategory = { key ->
                    toneEmoji = null
                    val target = starts[key] ?: 0
                    scope.launch { gridState.animateScrollToItem(target) }
                },
                onAbc = { session.closePanel() },
                onBackspace = { session.controller.onBackspace() }
            )
        }
    }
}

private fun buildSections(usage: EmojiUsage, visible: (Emoji) -> Boolean): List<EmojiSection> {
    val sections = mutableListOf<EmojiSection>()
    val recent = usage.recent.mapNotNull { EmojiCatalog.find(it) }.filter(visible)
    if (recent.isNotEmpty()) {
        sections += EmojiSection(RECENT_KEY, "Recent", "🕘", recent)
    }
    for (category in EmojiCategory.entries) {
        sections += EmojiSection(
            key = category.name,
            title = category.label,
            symbol = category.symbol,
            emojis = EmojiCatalog.byCategory(category).filter(visible)
        )
    }
    return sections
}

private fun sectionStarts(sections: List<EmojiSection>): Map<String, Int> {
    var index = 0
    val starts = mutableMapOf<String, Int>()
    for (section in sections) {
        starts[section.key] = index
        index += 1 + section.emojis.size
    }
    return starts
}

private fun buildGridItems(sections: List<EmojiSection>): List<EmojiGridItem> = buildList {
    for (section in sections) {
        add(EmojiGridItem.Header(section.key, section.title))
        for (emoji in section.emojis) {
            add(EmojiGridItem.Cell(section.key, emoji))
        }
    }
}

private const val RECENT_KEY = "recent"

private fun shownEmoji(emoji: Emoji, skinTone: Int): String =
    if (emoji.skinTone) EmojiCatalog.withSkinTone(emoji.value, skinTone) else emoji.value

@Composable
private fun EmojiSectionHeader(title: String) {
    Text(
        text = title,
        color = LocalNovaPalette.current.muted,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun EmojiSearchResults(
    emojis: List<Emoji>,
    query: String,
    skinTone: Int,
    useIosFont: Boolean,
    iosFont: IosEmojiFont,
    onEmojiClick: (Emoji) -> Unit,
    onEmojiLongClick: (Emoji) -> Unit
) {
    val palette = LocalNovaPalette.current
    if (emojis.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No emoji found for \"$query\". Try another word.",
                color = palette.muted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(8),
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item(key = "search-header", span = { GridItemSpan(maxLineSpan) }) {
            EmojiSectionHeader("Search results")
        }
        items(emojis, key = { it.value }) { emoji ->
            EmojiCell(
                emoji = emoji,
                shown = shownEmoji(emoji, skinTone),
                useIosFont = useIosFont,
                iosFont = iosFont,
                onClick = { onEmojiClick(emoji) },
                onLongClick = { onEmojiLongClick(emoji) }
            )
        }
    }
}

@Composable
private fun TonePickerPopup(
    emoji: Emoji,
    useIosFont: Boolean,
    iosFont: IosEmojiFont,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val outsideInteraction = remember { MutableInteractionSource() }
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(interactionSource = outsideInteraction, indication = null) { onDismiss() }
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(palette.keyCap)
                .border(1.dp, palette.keyBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0..5) {
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .semantics {
                            contentDescription = if (index == 0) "Default skin tone" else "Skin tone $index"
                        }
                        .clickable(interactionSource = interaction, indication = null) {
                            feedback()
                            onSelect(index)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val toned = EmojiCatalog.withSkinTone(emoji.value, index)
                    Text(
                        text = toned,
                        fontSize = 28.sp,
                        fontFamily = emojiFontFamily(useIosFont, iosFont, toned)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmojiBottomBar(
    activeKey: String,
    onSelectCategory: (String) -> Unit,
    onAbc: () -> Unit,
    onBackspace: () -> Unit
) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        PanelBarKey(description = "Back to letters", onClick = onAbc) {
            Text(text = "ABC", color = palette.keyText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmojiCategoryChip("🕘", "Recent", activeKey == RECENT_KEY) { onSelectCategory(RECENT_KEY) }
            for (category in EmojiCategory.entries) {
                EmojiCategoryChip(
                    symbol = category.symbol,
                    description = category.label,
                    selected = activeKey == category.name
                ) { onSelectCategory(category.name) }
            }
        }
        PanelBarKey(
            description = "Backspace",
            onClick = {
                feedback()
                onBackspace()
            },
            onRepeat = onBackspace
        ) {
            NovaGlyph(
                glyph = KeyboardGlyph.BACKSPACE,
                color = palette.keyText,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun PanelBarKey(
    description: String,
    onClick: () -> Unit,
    onRepeat: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val currentOnRepeat by rememberUpdatedState(onRepeat)
    var pressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)

    // While the key is held, an optional action repeats until the finger lifts.
    LaunchedEffect(pressed) {
        if (pressed && currentOnRepeat != null) {
            delay(400L)
            while (true) {
                currentOnRepeat?.invoke()
                delay(55L)
            }
        }
    }

    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 36.dp)
            .clip(shape)
            .background(if (pressed) palette.keyPressed else palette.keyCap)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {
                        feedback()
                        onClick()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun EmojiSearchBox(query: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(palette.keyCap)
            .semantics { contentDescription = "Search emoji" }
            .clickable(interactionSource = interaction, indication = null) {
                feedback()
                onClick()
            }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        NovaGlyph(
            glyph = KeyboardGlyph.SEARCH,
            color = palette.muted,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = if (query.isBlank()) "Search Emoji" else query,
            color = if (query.isBlank()) palette.muted else palette.keyText,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PanelIconButton(label: String, description: String, onClick: () -> Unit) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(palette.keyCap)
            .semantics { contentDescription = description }
            .clickable(interactionSource = interaction, indication = null) {
                feedback()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = palette.muted, fontSize = 12.sp)
    }
}

@Composable
private fun EmojiCategoryChip(symbol: String, description: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.30f) else Color.Transparent)
            .semantics { contentDescription = description }
            .clickable(interactionSource = interaction, indication = null) {
                feedback()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = symbol, color = palette.keyText, fontSize = 17.sp)
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .size(width = 12.dp, height = 2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(palette.accentLight)
            )
        }
    }
}

@Composable
private fun EmojiCell(
    emoji: Emoji,
    shown: String,
    useIosFont: Boolean,
    iosFont: IosEmojiFont,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val feedback = LocalKeyFeedback.current
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .semantics { contentDescription = emoji.name }
            .pointerInput(emoji.value) {
                detectTapGestures(
                    onTap = {
                        feedback()
                        onClick()
                    },
                    onLongPress = {
                        feedback()
                        onLongClick()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = shown,
            fontSize = 30.sp,
            fontFamily = emojiFontFamily(useIosFont, iosFont, shown)
        )
    }
}

/** Font for [shown]: the bundled iOS font when it has the glyph, otherwise null (phone font). */
private fun emojiFontFamily(useIosFont: Boolean, iosFont: IosEmojiFont, shown: String): FontFamily? =
    if (useIosFont && iosFont.hasIosGlyph(shown)) iosFont.family else null

@Composable
private fun EmojiSearchKeypad(
    query: String,
    recentSearches: List<String>,
    onQueryChange: (String) -> Unit,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 3.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (recentSearches.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Recent:", color = LocalNovaPalette.current.muted, fontSize = 11.sp)
                for (term in recentSearches) {
                    SelectChip(text = term, selected = false) { onQueryChange(term) }
                }
            }
        }
        KeypadRow {
            for (letter in "qwertyuiop") KeypadKey(letter.toString(), Modifier.weight(1f)) {
                onQueryChange(query + letter)
            }
        }
        KeypadRow(modifier = Modifier.padding(horizontal = 12.dp)) {
            for (letter in "asdfghjkl") KeypadKey(letter.toString(), Modifier.weight(1f)) {
                onQueryChange(query + letter)
            }
        }
        KeypadRow {
            KeypadKey("⌫", Modifier.weight(1.3f)) { onQueryChange(query.dropLast(1)) }
            for (letter in "zxcvbnm") KeypadKey(letter.toString(), Modifier.weight(1f)) {
                onQueryChange(query + letter)
            }
            KeypadKey("Space", Modifier.weight(1.3f)) { onQueryChange(query + " ") }
        }
        KeypadRow {
            KeypadKey("Cancel", Modifier.weight(1f)) { onCancel() }
            KeypadKey("Search", Modifier.weight(1.6f), primary = true) { onDone() }
        }
    }
}

@Composable
private fun KeypadRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

@Composable
private fun KeypadKey(
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalNovaPalette.current
    val feedback = LocalKeyFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(if (primary) palette.accent else palette.keyCap)
            .clickable(interactionSource = interaction, indication = null) {
                feedback()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (primary) Color.White else palette.keyText,
            fontSize = 13.sp,
            fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
