package com.nova.aikeyboard.translation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TanglishDetectorTest {

    @Test
    fun detectsTanglishExampleSentences() {
        assertEquals(TranslationDirection.TANGLISH_TO_ENGLISH, TanglishDetector.detect("naan inniku college pogala"))
        assertEquals(TranslationDirection.TANGLISH_TO_ENGLISH, TanglishDetector.detect("nee saptiya"))
        assertEquals(TranslationDirection.TANGLISH_TO_ENGLISH, TanglishDetector.detect("enna panra"))
        assertEquals(TranslationDirection.TANGLISH_TO_ENGLISH, TanglishDetector.detect("unaku enna pudikum"))
        assertEquals(TranslationDirection.TANGLISH_TO_ENGLISH, TanglishDetector.detect("naan konjam late ah varen"))
    }

    @Test
    fun detectsEnglishSentence() {
        assertEquals(TranslationDirection.ENGLISH_TO_TAMIL, TanglishDetector.detect("I didn't go to college today"))
        assertEquals(TranslationDirection.ENGLISH_TO_TAMIL, TanglishDetector.detect("Please send the meeting notes"))
    }

    @Test
    fun detectsTamilScript() {
        assertTrue(TanglishDetector.hasTamilScript("வணக்கம் நண்பா"))
        assertEquals(TranslationDirection.TAMIL_TO_ENGLISH, TanglishDetector.detect("வணக்கம் நண்பா"))
        assertFalse(TanglishDetector.hasTamilScript("vanakkam nanba"))
    }

    @Test
    fun detectsMixedScriptAndTanglish() {
        assertEquals(TranslationDirection.MIXED_TO_ENGLISH, TanglishDetector.detect("நான் office ku poren"))
    }

    @Test
    fun unknownTextDefaultsToTanglish() {
        assertEquals(TranslationDirection.TANGLISH_TO_ENGLISH, TanglishDetector.detect("xyzzy"))
    }
}
