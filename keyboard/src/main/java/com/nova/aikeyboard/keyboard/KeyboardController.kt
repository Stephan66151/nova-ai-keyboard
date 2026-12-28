package com.nova.aikeyboard.keyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Which key layout is visible. */
enum class LayoutMode { LETTERS, NUMBERS, SYMBOLS }

/** One suggestion chip. [replaceCount] is the number of typed characters it replaces. */
data class Suggestion(val word: String, val replaceCount: Int)

/**
 * State machine of the keyboard. It has no Android UI dependencies, so it can
 * be unit tested with a fake [TextEditor].
 */
class KeyboardController(private val editor: TextEditor) {

    /** Current shift state. Read by Compose UI to redraw the keys. */
    var shiftState by mutableStateOf(ShiftState.OFF)
        private set

    /** True when the focused field is a password-style field. */
    var isSensitiveField by mutableStateOf(false)
        private set

    /** Current key layout. */
    var layout by mutableStateOf(LayoutMode.LETTERS)
        private set

    /** Word completion chips for the word at the cursor. */
    var suggestions by mutableStateOf<List<Suggestion>>(emptyList())
        private set

    /** True when the field asks for Search / Go; the action key shows a search icon. */
    var isSearchAction by mutableStateOf(false)
        private set

    private var suggestionsEnabled = true

    /** Called from settings changes. Suggestions are never computed in password fields. */
    fun setSuggestionsEnabled(enabled: Boolean) {
        suggestionsEnabled = enabled
        refreshSuggestions()
    }

    /** Recomputes the suggestion chips for the current cursor position. */
    fun refreshSuggestions() {
        if (!suggestionsEnabled || isSensitiveField || layout != LayoutMode.LETTERS) {
            if (suggestions.isNotEmpty()) suggestions = emptyList()
            return
        }
        val before = editor.getTextBeforeCursor(48)?.toString().orEmpty()
        suggestions = SuggestionEngine.suggestionsFor(before)
    }

    /** Short tap on Shift: toggles one-shot uppercase. */
    fun onShiftTap() {
        shiftState = when (shiftState) {
            ShiftState.OFF -> ShiftState.ON
            ShiftState.ON -> ShiftState.OFF
            ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
    }

    /** Long press on Shift: toggles Caps Lock. */
    fun onShiftLongPress() {
        shiftState = if (shiftState == ShiftState.CAPS_LOCK) ShiftState.OFF else ShiftState.CAPS_LOCK
    }

    /** Types a letter key. The input [letter] is always lowercase. */
    fun onLetter(letter: Char) {
        val text = when (shiftState) {
            ShiftState.OFF -> letter.lowercaseChar().toString()
            ShiftState.ON, ShiftState.CAPS_LOCK -> letter.uppercaseChar().toString()
        }
        editor.commitText(text)
        clearOneShotShift()
        refreshSuggestions()
    }

    fun onSpace() {
        editor.commitText(" ")
        clearOneShotShift()
        refreshSuggestions()
    }

    fun onComma() {
        editor.commitText(",")
        clearOneShotShift()
        refreshSuggestions()
    }

    fun onPeriod() {
        editor.commitText(".")
        clearOneShotShift()
        refreshSuggestions()
    }

    /** Types a number or symbol key from the numbers and symbols layouts. */
    fun onSymbol(symbol: String) {
        editor.commitText(symbol)
        clearOneShotShift()
        refreshSuggestions()
    }

    /** Switches between the letters, numbers and symbols layouts. */
    fun onLayoutChange(mode: LayoutMode) {
        layout = mode
        refreshSuggestions()
    }

    /** Replaces the typed part of the current word with a suggestion and adds a space. */
    fun onSuggestion(suggestion: Suggestion) {
        repeat(suggestion.replaceCount) { editor.deleteBackward() }
        editor.commitText(suggestion.word + " ")
        clearOneShotShift()
        refreshSuggestions()
    }

    fun onBackspace() {
        editor.deleteBackward()
        refreshSuggestions()
    }

    fun onEnter() {
        editor.performEnter()
        refreshSuggestions()
    }

    fun onCursorLeft() {
        editor.moveCursor(-1)
        refreshSuggestions()
    }

    fun onCursorRight() {
        editor.moveCursor(1)
        refreshSuggestions()
    }

    /** Called when a new input field is connected. */
    fun onStartInput(inputType: Int) {
        isSensitiveField = isSensitiveInputType(inputType)
        isSearchAction = editor.isSearchAction()
        shiftState = ShiftState.OFF
        layout = LayoutMode.LETTERS
        refreshSuggestions()
    }

    /** Called when the input field is disconnected. */
    fun onFinishInput() {
        isSensitiveField = false
        isSearchAction = false
        shiftState = ShiftState.OFF
        layout = LayoutMode.LETTERS
        suggestions = emptyList()
    }

    private fun clearOneShotShift() {
        if (shiftState == ShiftState.ON) {
            shiftState = ShiftState.OFF
        }
    }
}
