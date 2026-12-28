package com.nova.aikeyboard.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceLanguagesTest {

    @Test
    fun allExpectedLanguagesExistWithSpeechTags() {
        val codes = VoiceLanguages.all.map { it.code }
        for (expected in listOf("en", "ta", "hi", "te", "ml", "kn", "bn", "mr", "ja", "ko", "th", "zh", "fr", "es", "de", "ar")) {
            assertTrue("Missing language $expected", expected in codes)
        }
        assertTrue(VoiceLanguages.all.all { it.speechTag.contains('-') })
        assertEquals(codes.size, codes.distinct().size)
    }

    @Test
    fun speechTagMapsToLabel() {
        assertEquals("Tamil", VoiceLanguages.labelForSpeechTag("ta-IN"))
        assertEquals("English", VoiceLanguages.labelForSpeechTag("en_US"))
        assertEquals("Japanese", VoiceLanguages.labelForSpeechTag("ja-JP"))
        assertNull(VoiceLanguages.labelForSpeechTag(null))
        assertNull(VoiceLanguages.labelForSpeechTag(""))
    }

    @Test
    fun unknownCodeFallsBackToEnglish() {
        assertEquals("en", VoiceLanguages.byCode("xx").code)
        assertEquals("ta", VoiceLanguages.byCode("ta").code)
    }

    @Test
    fun detectsTamilScriptAndTanglish() {
        assertEquals("Tamil", VoiceLanguages.detectSourceLabel("நான் நாளைக்கு உன்னை சந்திக்கிறேன்."))
        assertEquals("Tanglish", VoiceLanguages.detectSourceLabel("Na tomorrow school poren."))
        assertEquals("English", VoiceLanguages.detectSourceLabel("I will meet you tomorrow."))
        assertNull(VoiceLanguages.detectSourceLabel("   "))
    }
}
