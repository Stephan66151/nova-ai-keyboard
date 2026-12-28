package com.nova.aikeyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Controller tests for layouts, symbols, suggestions and sensitive fields. */
class KeyboardFeatureTest {

    private class BufferEditor : TextEditor {
        val text = StringBuilder()
        var selectionStart = 0
        var selectionEnd = 0

        override fun commitText(text: CharSequence) {
            if (selectionEnd > selectionStart) {
                this.text.delete(selectionStart, selectionEnd)
                selectionEnd = selectionStart
            }
            this.text.insert(selectionStart, text)
            selectionStart += text.length
            selectionEnd = selectionStart
        }

        override fun deleteBackward(): Boolean {
            if (selectionStart == 0) return false
            text.deleteCharAt(selectionStart - 1)
            selectionStart--
            selectionEnd = selectionStart
            return true
        }

        override fun deleteForward(): Boolean = false

        override fun moveCursor(delta: Int): Boolean {
            selectionStart = (selectionStart + delta).coerceIn(0, text.length)
            selectionEnd = selectionStart
            return true
        }

        override fun performEnter() {
            commitText("\n")
        }

        override fun hasSelection(): Boolean = selectionEnd > selectionStart

        override fun getTextBeforeCursor(maxChars: Int): CharSequence =
            text.substring(0, selectionStart).takeLast(maxChars)

        override fun getSelectedText(): CharSequence? =
            if (selectionEnd > selectionStart) text.substring(selectionStart, selectionEnd) else null

        override fun getAllText(): CharSequence = text

        var searchAction = false

        override fun isSearchAction(): Boolean = searchAction
    }

    @Test
    fun numbersAndSymbolsLayoutsSwitchAndType() {
        val editor = BufferEditor()
        val controller = KeyboardController(editor)
        assertEquals(LayoutMode.LETTERS, controller.layout)

        controller.onLayoutChange(LayoutMode.NUMBERS)
        assertEquals(LayoutMode.NUMBERS, controller.layout)
        controller.onSymbol("5")
        controller.onSymbol("₹")
        assertEquals("5₹", editor.text.toString())

        controller.onLayoutChange(LayoutMode.SYMBOLS)
        controller.onSymbol("@")
        assertEquals("5₹@", editor.text.toString())

        controller.onLayoutChange(LayoutMode.LETTERS)
        controller.onLetter('a')
        assertEquals("5₹@a", editor.text.toString())
    }

    @Test
    fun suggestionsAppearWhileTypingAndInsertOnTap() {
        val editor = BufferEditor()
        val controller = KeyboardController(editor)
        controller.onLetter('h')
        controller.onLetter('e')
        controller.onLetter('l')
        val suggestions = controller.suggestions
        assertTrue(suggestions.isNotEmpty())
        val first = suggestions.first()
        assertTrue(first.word.startsWith("Hel").not() && first.word.startsWith("hel"))

        controller.onSuggestion(first)
        // "hel" is replaced by the suggestion plus a space.
        assertEquals(first.word + " ", editor.text.toString())
        assertTrue(controller.suggestions.isEmpty())
    }

    @Test
    fun suggestionsAreOffInPasswordFields() {
        val editor = BufferEditor()
        val controller = KeyboardController(editor)
        controller.onStartInput(android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD)
        editor.commitText("hel")
        controller.refreshSuggestions()
        assertTrue(controller.isSensitiveField)
        assertTrue(controller.suggestions.isEmpty())
    }

    @Test
    fun suggestionsCanBeDisabled() {
        val editor = BufferEditor()
        val controller = KeyboardController(editor)
        controller.setSuggestionsEnabled(false)
        editor.commitText("hel")
        controller.refreshSuggestions()
        assertTrue(controller.suggestions.isEmpty())
    }

    @Test
    fun suggestionsStayEmptyOutsideLettersLayout() {
        val editor = BufferEditor()
        val controller = KeyboardController(editor)
        editor.commitText("hel")
        controller.onLayoutChange(LayoutMode.NUMBERS)
        assertTrue(controller.suggestions.isEmpty())
        assertEquals(ShiftState.OFF, controller.shiftState)
        assertFalse(controller.isSensitiveField)
    }

    @Test
    fun searchFieldsShowSearchActionAndResetOnFinish() {
        val editor = BufferEditor()
        val controller = KeyboardController(editor)
        editor.searchAction = true
        controller.onStartInput(android.text.InputType.TYPE_CLASS_TEXT)
        assertTrue(controller.isSearchAction)
        controller.onFinishInput()
        assertFalse(controller.isSearchAction)
    }

    @Test
    fun numberRowDigitsTypeThroughSymbolAction() {
        val editor = BufferEditor()
        val controller = KeyboardController(editor)
        // The number row above the letters uses the same symbol entry path.
        for (digit in "1234567890") controller.onSymbol(digit.toString())
        assertEquals("1234567890", editor.text.toString())
        assertEquals(LayoutMode.LETTERS, controller.layout)
    }
}
