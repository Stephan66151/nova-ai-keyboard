package com.nova.aikeyboard.keyboard

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import kotlin.math.abs

/**
 * [TextEditor] backed by the active Android [InputConnection].
 *
 * Every method is safe when the connection is null: the keyboard never crashes
 * when no field is connected.
 */
class InputConnectionEditor(
    private val inputConnection: () -> InputConnection?,
    private val sendDefaultEditorAction: () -> Boolean,
    private val sendKeyEvent: (KeyEvent) -> Boolean = { false }
) : TextEditor {

    private var editorInfo: EditorInfo? = null

    override fun updateEditorInfo(info: EditorInfo?) {
        editorInfo = info
    }

    override fun isSearchAction(): Boolean {
        val action = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
        return action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_GO
    }

    override fun commitText(text: CharSequence) {
        inputConnection()?.commitText(text, 1)
    }

    override fun getTextBeforeCursor(maxChars: Int): CharSequence? =
        runCatching { inputConnection()?.getTextBeforeCursor(maxChars, 0) }.getOrNull()

    override fun getSelectedText(): CharSequence? =
        runCatching { inputConnection()?.getSelectedText(0) }.getOrNull()

    override fun getAllText(): CharSequence? =
        runCatching {
            inputConnection()?.getExtractedText(ExtractedTextRequest(), 0)?.text
        }.getOrNull()

    override fun replaceAllText(text: CharSequence): Boolean {
        val connection = inputConnection() ?: return false
        val length = getAllText()?.length ?: return false
        if (!connection.setSelection(0, length)) return false
        connection.commitText(text, 1)
        return true
    }

    override fun hasSelection(): Boolean {
        val connection = inputConnection() ?: return false
        return hasSelection(connection)
    }

    private fun hasSelection(connection: InputConnection): Boolean {
        val selected = runCatching { connection.getSelectedText(0) }.getOrNull()
        if (!selected.isNullOrEmpty()) return true
        val extracted = runCatching {
            connection.getExtractedText(ExtractedTextRequest(), 0)
        }.getOrNull() ?: return false
        return extracted.selectionStart >= 0 && extracted.selectionEnd > extracted.selectionStart
    }

    override fun deleteBackward(): Boolean {
        val connection = inputConnection() ?: return false
        if (hasSelection(connection)) {
            // Committing empty text removes the selected text.
            connection.commitText("", 1)
            return true
        }
        val deleted = connection.deleteSurroundingTextInCodePoints(1, 0)
        if (deleted) return true
        return connection.deleteSurroundingText(1, 0)
    }

    override fun deleteForward(): Boolean {
        val connection = inputConnection() ?: return false
        if (hasSelection(connection)) {
            connection.commitText("", 1)
            return true
        }
        val deleted = connection.deleteSurroundingTextInCodePoints(0, 1)
        if (deleted) return true
        return connection.deleteSurroundingText(0, 1)
    }

    override fun moveCursor(delta: Int): Boolean {
        if (delta == 0) return false
        val connection = inputConnection() ?: return false

        val extracted = runCatching {
            connection.getExtractedText(ExtractedTextRequest(), 0)
        }.getOrNull()

        if (extracted != null && extracted.selectionStart >= 0 && extracted.selectionEnd >= 0) {
            val start = extracted.selectionStart
            val end = extracted.selectionEnd
            val newPosition = when {
                // With an active selection, a cursor key collapses the selection.
                start != end && delta < 0 -> start
                start != end -> end
                delta < 0 -> moveByCodePoints(extracted.text, start, delta)
                else -> moveByCodePoints(extracted.text, end, delta)
            }
            return connection.setSelection(newPosition, newPosition)
        }

        // Fallback for fields that do not provide extracted text (for example some web editors).
        val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        var handled = false
        repeat(abs(delta)) {
            if (sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))) handled = true
            if (sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))) handled = true
        }
        return handled
    }

    override fun performEnter() {
        if (sendDefaultEditorAction()) return
        inputConnection()?.commitText("\n", 1)
    }
}

/**
 * Moves a text index by [delta] code points. Surrogate pairs (most emoji) are
 * never split: one step moves across the whole pair.
 */
internal fun moveByCodePoints(text: CharSequence, index: Int, delta: Int): Int {
    var position = index.coerceIn(0, text.length)
    val step = if (delta < 0) -1 else 1
    repeat(abs(delta)) {
        if (step > 0) {
            if (position >= text.length) return position
            position = if (position + 1 < text.length &&
                Character.isHighSurrogate(text[position]) &&
                Character.isLowSurrogate(text[position + 1])
            ) {
                position + 2
            } else {
                position + 1
            }
        } else {
            if (position <= 0) return position
            position = if (position >= 2 &&
                Character.isLowSurrogate(text[position - 1]) &&
                Character.isHighSurrogate(text[position - 2])
            ) {
                position - 2
            } else {
                position - 1
            }
        }
    }
    return position
}
