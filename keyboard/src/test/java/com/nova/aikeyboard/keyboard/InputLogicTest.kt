package com.nova.aikeyboard.keyboard

import android.text.InputType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputLogicTest {

    @Test
    fun moveByCodePointsMovesOverAsciiText() {
        val text = "hello"
        assertEquals(3, moveByCodePoints(text, 1, 2))
        assertEquals(1, moveByCodePoints(text, 3, -2))
        assertEquals(5, moveByCodePoints(text, 4, 1))
        assertEquals(0, moveByCodePoints(text, 1, -1))
    }

    @Test
    fun moveByCodePointsClampsAtTextBoundaries() {
        val text = "abc"
        assertEquals(0, moveByCodePoints(text, 0, -1))
        assertEquals(3, moveByCodePoints(text, 3, 1))
        assertEquals(3, moveByCodePoints(text, 3, 5))
        assertEquals(0, moveByCodePoints(text, 0, -5))
    }

    @Test
    fun moveByCodePointsDoesNotSplitSurrogatePair() {
        // "a" + U+1F600 (2 UTF-16 units) + "b"
        val text = "a\uD83D\uDE00b"
        assertEquals(3, moveByCodePoints(text, 1, 1))
        assertEquals(1, moveByCodePoints(text, 3, -1))
        assertEquals(4, moveByCodePoints(text, 3, 1))
        assertEquals(3, moveByCodePoints(text, 4, -1))
        assertEquals(0, moveByCodePoints(text, 3, -2))
    }

    @Test
    fun moveByCodePointsOnEmojiOnlyText() {
        val text = "\uD83D\uDD25" // U+1F525 fire, 2 UTF-16 units
        assertEquals(0, moveByCodePoints(text, 0, -1))
        assertEquals(0, moveByCodePoints(text, 2, -1))
        assertEquals(2, moveByCodePoints(text, 0, 1))
        assertEquals(2, moveByCodePoints(text, 2, 1))
    }

    @Test
    fun passwordVariationsAreSensitive() {
        assertTrue(isSensitiveInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD))
        assertTrue(isSensitiveInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))
        assertTrue(isSensitiveInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD))
        assertTrue(isSensitiveInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
    }

    @Test
    fun normalFieldsAreNotSensitive() {
        assertFalse(isSensitiveInputType(InputType.TYPE_CLASS_TEXT))
        assertFalse(isSensitiveInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_NORMAL))
        assertFalse(isSensitiveInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
        assertFalse(isSensitiveInputType(InputType.TYPE_CLASS_NUMBER))
        assertFalse(isSensitiveInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_NORMAL))
        assertFalse(isSensitiveInputType(InputType.TYPE_CLASS_PHONE))
        assertFalse(isSensitiveInputType(InputType.TYPE_NULL))
    }
}
