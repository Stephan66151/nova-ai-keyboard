package com.nova.aikeyboard.voice

/** Pure text rules used by NOVA Live Voice. Unit tested without Android. */
object LiveVoiceText {

    /**
     * Builds the text that goes into the active field.
     * For [insertOriginal] and [insertTranslation] both, the original comes
     * first and the translation is on the next line.
     */
    fun buildInsertText(
        original: String,
        translated: String?,
        insertOriginal: Boolean,
        insertTranslation: Boolean
    ): String {
        val o = original.trim()
        val t = translated?.trim()?.takeIf { it.isNotEmpty() }
        return when {
            insertOriginal && insertTranslation -> if (t != null) "$o\n$t" else o
            insertTranslation -> t ?: o
            insertOriginal -> o
            else -> o
        }
    }

    /**
     * Adds a space before [text] when the field already has a non-space
     * character at the cursor. New lines need no extra space.
     */
    fun spaced(existingBefore: String?, text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ""
        val last = existingBefore?.lastOrNull() ?: return trimmed
        return if (last.isWhitespace()) trimmed else " $trimmed"
    }

    /** True when a finalized segment is the same as the previous inserted one. */
    fun isDuplicate(previousOriginal: String?, nextOriginal: String): Boolean {
        val previous = previousOriginal?.trim()?.lowercase().orEmpty()
        val next = nextOriginal.trim().lowercase()
        return previous.isNotEmpty() && previous == next
    }
}
