package com.nova.aikeyboard.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveVoiceTextTest {

    @Test
    fun bothModeJoinsOriginalAndTranslationOnNewLine() {
        assertEquals(
            "நான் நாளைக்கு வருகிறேன்.\nI will come tomorrow.",
            LiveVoiceText.buildInsertText("நான் நாளைக்கு வருகிறேன்.", "I will come tomorrow.", true, true)
        )
    }

    @Test
    fun translationOnlyFallsBackToOriginalWhenTranslationMissing() {
        assertEquals("hello", LiveVoiceText.buildInsertText("hello", null, false, true))
        assertEquals("hello", LiveVoiceText.buildInsertText("hello", "  ", false, true))
        assertEquals("Hello", LiveVoiceText.buildInsertText("வணக்கம்", "Hello", false, true))
    }

    @Test
    fun originalOnlyIgnoresTranslation() {
        assertEquals("வணக்கம்", LiveVoiceText.buildInsertText("வணக்கம்", "Hello", true, false))
    }

    @Test
    fun addsSpaceOnlyAfterNonWhitespace() {
        assertEquals("hello", LiveVoiceText.spaced(null, "hello"))
        assertEquals(" world", LiveVoiceText.spaced("hello", "world"))
        assertEquals("world", LiveVoiceText.spaced("hello ", "world"))
        assertEquals("world", LiveVoiceText.spaced("line1\n", "world"))
        assertEquals("", LiveVoiceText.spaced("x", "   "))
    }

    @Test
    fun duplicateSegmentsAreDetectedIgnoringCaseAndSpaces() {
        assertTrue(LiveVoiceText.isDuplicate("Na tomorrow school poren.", " na tomorrow school poren. "))
        assertFalse(LiveVoiceText.isDuplicate("hello", "hello world"))
        assertFalse(LiveVoiceText.isDuplicate(null, "hello"))
        assertFalse(LiveVoiceText.isDuplicate("", ""))
    }
}
