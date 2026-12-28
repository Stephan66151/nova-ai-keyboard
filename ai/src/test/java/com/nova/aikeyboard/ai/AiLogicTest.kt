package com.nova.aikeyboard.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiLogicTest {

    @Test
    fun geminiResponseJoinsTextParts() {
        val body = GeminiResponse(
            candidates = listOf(
                GeminiCandidate(content = GeminiContent(parts = listOf(GeminiPart("Hello "), GeminiPart("NOVA"))))
            )
        )
        assertEquals("Hello NOVA", parseGeminiResponse(body))
    }

    @Test
    fun emptyResponsesReturnNull() {
        assertNull(parseGeminiResponse(null))
        assertNull(parseGeminiResponse(GeminiResponse(candidates = emptyList())))
        assertNull(parseChatResponse(ChatResponse(choices = emptyList())))
        assertNull(parseGeminiResponse(GeminiResponse(candidates = listOf(GeminiCandidate(content = GeminiContent(parts = listOf(GeminiPart("  "))))))))
    }

    @Test
    fun chatResponseIsTrimmed() {
        val body = ChatResponse(choices = listOf(ChatChoice(ChatMessage("assistant", "  OK\n"))))
        assertEquals("OK", parseChatResponse(body))
    }

    @Test
    fun geminiUrlUsesModelAndKey() {
        val config = AiProviderConfig(AiProviderType.GEMINI, "test-key", "gemini-2.5-flash")
        val url = buildGeminiUrl(config)
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=test-key",
            url
        )
    }

    @Test
    fun chatUrlHandlesOpenAiAndCompatibleEndpoints() {
        val openAi = AiProviderConfig(AiProviderType.OPENAI, "k", "gpt-4o-mini")
        assertEquals("https://api.openai.com/v1/chat/completions", buildChatUrl(openAi))

        val custom = AiProviderConfig(AiProviderType.COMPATIBLE, "k", "my-model", "https://example.com/v1/")
        assertEquals("https://example.com/v1/chat/completions", buildChatUrl(custom))

        val missing = AiProviderConfig(AiProviderType.COMPATIBLE, "k", "my-model", "")
        assertEquals("", buildChatUrl(missing))
    }

    @Test
    fun httpErrorsGiveClearMessages() {
        assertTrue(httpErrorMessage(401, null).contains("API key was rejected"))
        assertTrue(httpErrorMessage(429, null).contains("Rate limit"))
        assertTrue(httpErrorMessage(503, null).contains("server error"))
        assertTrue(httpErrorMessage(404, "models/foo is not found").contains("not found"))
        assertTrue(httpErrorMessage(400, "bad") .contains("Bad request"))
    }

    @Test
    fun noCreditErrorHasClearMessage() {
        val message = httpErrorMessage(429, "You have no credits remaining. Add credits to continue using the API.")
        assertTrue(message.contains("No credits left"))
        assertTrue(message.contains("Gemini"))
        assertTrue(isNoCreditError("insufficient_quota"))
        assertTrue(isNoCreditError("credit_balance_exhausted"))
        assertTrue(!isNoCreditError("Rate limit reached for requests"))
    }

    @Test
    fun openAiKeyUnderGeminiIsDetected() {
        assertEquals(AiProviderType.OPENAI, inferProviderFromKey("sk-proj-abc", AiProviderType.GEMINI))
        assertNull(inferProviderFromKey("sk-proj-abc", AiProviderType.OPENAI))
        assertNull(inferProviderFromKey("sk-or-v1-abc", AiProviderType.COMPATIBLE))
        assertEquals(AiProviderType.GEMINI, inferProviderFromKey("AIzaSyTest", AiProviderType.OPENAI))
        assertNull(inferProviderFromKey("AIzaSyTest", AiProviderType.GEMINI))
        assertEquals(AiProviderType.GEMINI, inferProviderFromKey("AQ.Ab8Test", AiProviderType.OPENAI))
        assertNull(inferProviderFromKey("AQ.Ab8Test", AiProviderType.GEMINI))
        assertNull(inferProviderFromKey("AQ.Ab8Test", AiProviderType.COMPATIBLE))
    }

    @Test
    fun keyProviderMismatchGivesClearMessage() {
        assertTrue(keyProviderMismatch(AiProviderType.GEMINI, "sk-proj-abc")!!.contains("OpenAI key"))
        assertTrue(keyProviderMismatch(AiProviderType.OPENAI, "AIzaSyTest")!!.contains("Gemini key"))
        assertTrue(keyProviderMismatch(AiProviderType.OPENAI, "AQ.Ab8Test")!!.contains("Gemini key"))
        assertNull(keyProviderMismatch(AiProviderType.OPENAI, "sk-proj-abc"))
        assertNull(keyProviderMismatch(AiProviderType.COMPATIBLE, "sk-anything"))
    }

    @Test
    fun providerErrorDetailReadsJsonMessage() {
        val json = """{"error":{"code":400,"message":"API key not valid"}}"""
        assertEquals("API key not valid", providerErrorDetail(json))
        assertNull(providerErrorDetail("not json"))
        assertNull(providerErrorDetail(null))
    }

    @Test
    fun tanglishPromptContainsExamplesAndWholeSentenceRule() {
        val prompt = NovaPrompts.systemFor(AiTool.TANGLISH_TO_ENGLISH)
        assertTrue(prompt.contains("naan inniku college pogala"))
        assertTrue(prompt.contains("I didn't go to college today."))
        assertTrue(prompt.contains("not word by word"))
    }

    @Test
    fun everyToolHasItsOwnPrompt() {
        val prompts = AiTool.entries.map { NovaPrompts.systemFor(it) }
        assertEquals(AiTool.entries.size, prompts.distinct().size)
    }

    @Test
    fun toneToolsUseToneNameInPrompt() {
        assertTrue(NovaPrompts.systemFor(AiTool.TONE_POLITE).contains("polite tone"))
        assertEquals("Tone: Polite", AiTool.TONE_POLITE.displayName)
        assertEquals("Grammar", AiTool.GRAMMAR.displayName)
    }

    @Test
    fun userPromptContainsInputText() {
        assertEquals("Text:\nhello", NovaPrompts.userFor(AiTool.GRAMMAR, "hello"))
    }
}
