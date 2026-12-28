package com.nova.aikeyboard.ai

import com.google.gson.annotations.SerializedName

data class GeminiPart(val text: String)

data class GeminiContent(
    val parts: List<GeminiPart>,
    val role: String? = null
)

data class GeminiSystemInstruction(val parts: List<GeminiPart>)

data class GeminiGenerationConfig(
    val temperature: Double = 0.4,
    val maxOutputTokens: Int = 1024
)

data class GeminiRequest(
    @SerializedName("system_instruction")
    val systemInstruction: GeminiSystemInstruction? = null,
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null
)

data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null
)

data class GeminiPromptFeedback(val blockReason: String? = null)

data class GeminiError(val message: String? = null)

data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null,
    val promptFeedback: GeminiPromptFeedback? = null,
    val error: GeminiError? = null
)

data class ChatMessage(val role: String, val content: String)

data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Double = 0.4
)

data class ChatChoice(val message: ChatMessage? = null)

data class ChatResponse(
    val choices: List<ChatChoice>? = null,
    val error: GeminiError? = null
)
