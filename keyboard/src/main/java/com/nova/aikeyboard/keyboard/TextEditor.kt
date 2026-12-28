package com.nova.aikeyboard.keyboard

import android.view.inputmethod.EditorInfo

/**
 * Text editing operations the keyboard needs from the focused text field.
 *
 * The production implementation talks to Android's InputConnection.
 * Tests use a fake implementation. Newer methods have safe defaults so old
 * fakes keep working.
 */
interface TextEditor {

    /** Replaces the current selection (or inserts at the cursor) with [text]. */
    fun commitText(text: CharSequence)

    /** Deletes the selection, or one code point before the cursor. */
    fun deleteBackward(): Boolean

    /** Deletes the selection, or one code point after the cursor. */
    fun deleteForward(): Boolean

    /** Moves the cursor by [delta] code points. A positive value moves forward. */
    fun moveCursor(delta: Int): Boolean

    /** Sends the editor action, or inserts a newline when the field is multiline. */
    fun performEnter()

    /** True when the field has a non-empty selection. */
    fun hasSelection(): Boolean

    /** Text before the cursor, up to [maxChars] characters. Used for suggestions. */
    fun getTextBeforeCursor(maxChars: Int): CharSequence? = null

    /** Currently selected text, or null when nothing is selected. */
    fun getSelectedText(): CharSequence? = null

    /** Full text of the focused field, or null when it is not available. */
    fun getAllText(): CharSequence? = null

    /** Selects the whole field and replaces it with [text]. */
    fun replaceAllText(text: CharSequence): Boolean = false

    /** Receives the focused field info, such as the IME action. */
    fun updateEditorInfo(info: EditorInfo?) {}

    /** True when the field asks for a Search / Go action. */
    fun isSearchAction(): Boolean = false
}
