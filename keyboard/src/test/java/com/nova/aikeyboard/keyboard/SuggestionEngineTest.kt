package com.nova.aikeyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionEngineTest {

    @Test
    fun prefixIsTheWordAtTheCursor() {
        assertEquals("hel", SuggestionEngine.prefixOf("say hel"))
        assertEquals("hello", SuggestionEngine.prefixOf("hello"))
        assertEquals("", SuggestionEngine.prefixOf("hello "))
        assertEquals("don't", SuggestionEngine.prefixOf("I don't"))
    }

    @Test
    fun shortPrefixGivesNoSuggestions() {
        assertTrue(SuggestionEngine.suggest("h").isEmpty())
        assertTrue(SuggestionEngine.suggest("").isEmpty())
    }

    @Test
    fun suggestionsExtendTheTypedPrefix() {
        val words = SuggestionEngine.suggest("hel")
        assertTrue(words.isNotEmpty())
        assertTrue(words.all { it.startsWith("hel") && it.length > 3 })
        assertEquals(3, words.size.coerceAtMost(3))
    }

    @Test
    fun exactWordIsNotSuggestedAgain() {
        assertFalse(SuggestionEngine.suggest("hello").contains("hello"))
    }

    @Test
    fun capitalizedPrefixGivesCapitalizedSuggestions() {
        val suggestions = SuggestionEngine.suggestionsFor("Hel")
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.all { it.word.first().isUpperCase() && it.replaceCount == 3 })
    }

    @Test
    fun lowercasePrefixGivesLowercaseSuggestions() {
        val suggestions = SuggestionEngine.suggestionsFor("hel")
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.all { it.word.first().isLowerCase() })
    }

    @Test
    fun tanglishWordIsDetectedFromTypedText() {
        assertTrue(SuggestionEngine.looksLikeTanglish("naan "))
        assertTrue(SuggestionEngine.looksLikeTanglish("enna panra"))
        assertFalse(SuggestionEngine.looksLikeTanglish("hello"))
    }
}
