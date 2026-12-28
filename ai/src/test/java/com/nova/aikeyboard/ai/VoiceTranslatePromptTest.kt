package com.nova.aikeyboard.ai

import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceTranslatePromptTest {

    @Test
    fun liveTranslatePromptNamesTargetLanguage() {
        val prompt = NovaPrompts.voiceTranslateSystem("Tamil", "English")
        assertTrue(prompt.contains("Tamil"))
        assertTrue(prompt.contains("natural English"))
        assertTrue(prompt.contains("Tanglish"))
        assertTrue(prompt.contains("Return only the translation"))
    }

    @Test
    fun liveTranslatePromptWorksWithoutSourceLanguage() {
        val prompt = NovaPrompts.voiceTranslateSystem(null, "Tamil")
        assertTrue(prompt.contains("natural Tamil"))
        assertTrue(prompt.contains("Tamil, English, Tanglish"))
    }
}
