package com.nova.aikeyboard.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceErrorMessageTest {

    @Test
    fun networkErrorExplainsConnection() {
        // SpeechRecognizer.ERROR_NETWORK = 2
        assertTrue(voiceErrorMessage(2).contains("internet"))
    }

    @Test
    fun noMatchAsksToSpeakAgain() {
        // SpeechRecognizer.ERROR_NO_MATCH = 7
        assertTrue(voiceErrorMessage(7).contains("No speech"))
    }

    @Test
    fun permissionErrorNamesMicrophone() {
        // SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS = 9
        assertTrue(voiceErrorMessage(9).contains("Microphone"))
    }

    @Test
    fun unsupportedLanguageIsReported() {
        // SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED = 12
        assertTrue(voiceErrorMessage(12).contains("not supported"))
    }

    @Test
    fun unknownCodeFallsBackWithCode() {
        assertEquals("Speech recognition failed (code 99). Try again.", voiceErrorMessage(99))
    }
}
