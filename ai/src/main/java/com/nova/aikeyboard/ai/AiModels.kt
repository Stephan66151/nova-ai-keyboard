package com.nova.aikeyboard.ai

/** Supported AI providers. Keys are never stored in code. */
enum class AiProviderType(val id: String, val label: String, val defaultModel: String, val baseUrl: String) {
    GEMINI("gemini", "Google Gemini", "gemini-3.5-flash-lite", "https://generativelanguage.googleapis.com"),
    OPENAI("openai", "OpenAI", "gpt-4o-mini", "https://api.openai.com/v1"),
    COMPATIBLE("compatible", "OpenAI-compatible", "", "");

    companion object {
        fun fromId(id: String): AiProviderType = entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

/** Configuration for one AI request. [apiKey] comes from the encrypted store. */
data class AiProviderConfig(
    val provider: AiProviderType,
    val apiKey: String,
    val model: String,
    val baseUrl: String = ""
)

sealed interface AiResult {
    data class Success(val text: String) : AiResult
    data class Failure(val message: String) : AiResult
}
