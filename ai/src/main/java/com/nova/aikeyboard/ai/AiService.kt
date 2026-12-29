package com.nova.aikeyboard.ai

import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

/** Raw HTTP calls. Kept small so the request format is easy to check. */
interface AiApi {
    @POST
    suspend fun gemini(@Url url: String, @Body body: GeminiRequest): Response<GeminiResponse>

    @POST
    suspend fun chat(
        @Url url: String,
        @Header("Authorization") authorization: String,
        @Body body: ChatRequest
    ): Response<ChatResponse>
}

/**
 * Sends prompts to the configured provider with Retrofit and OkHttp.
 * No typed text is ever sent from here automatically; only [generate] and
 * [testConnection] make a network request.
 */
class AiService(
    client: OkHttpClient = defaultClient()
) {
    private val api: AiApi = Retrofit.Builder()
        .baseUrl("https://nova.invalid/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AiApi::class.java)

    suspend fun generate(
        config: AiProviderConfig,
        tool: AiTool,
        input: String,
        translateTarget: String? = null
    ): AiResult {
        if (config.apiKey.isBlank()) {
            return AiResult.Failure("API key is missing. Add it in the NOVA app under AI settings.")
        }
        keyProviderMismatch(config.provider, config.apiKey)?.let {
            return AiResult.Failure(it)
        }
        return complete(config, NovaPrompts.systemFor(tool, translateTarget), NovaPrompts.userFor(tool, input))
    }

    /**
     * Translates recognized speech into [targetLanguage] with the configured
     * provider. Only called by NOVA Live Voice after the user starts it.
     */
    suspend fun translate(
        config: AiProviderConfig,
        text: String,
        sourceLanguage: String?,
        targetLanguage: String
    ): AiResult {
        if (config.apiKey.isBlank()) {
            return AiResult.Failure("Live translation needs an AI provider. Add your Gemini or OpenAI API key in the NOVA app under AI settings.")
        }
        keyProviderMismatch(config.provider, config.apiKey)?.let {
            return AiResult.Failure(it)
        }
        return complete(
            config,
            NovaPrompts.voiceTranslateSystem(sourceLanguage, targetLanguage),
            text
        )
    }

    suspend fun testConnection(config: AiProviderConfig): AiResult {
        if (config.apiKey.isBlank()) {
            return AiResult.Failure("No API key saved for this provider.")
        }
        keyProviderMismatch(config.provider, config.apiKey)?.let {
            return AiResult.Failure(it)
        }
        return complete(
            config,
            "You are a connection test. Reply with the single word OK.",
            "Connection test. Reply OK."
        )
    }

    private suspend fun complete(config: AiProviderConfig, system: String, user: String): AiResult {
        return try {
            when (config.provider) {
                AiProviderType.GEMINI -> callGemini(config, system, user)
                AiProviderType.OPENAI, AiProviderType.COMPATIBLE -> callChat(config, system, user)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            AiResult.Failure("No internet connection. Check your network and try again.")
        } catch (e: SocketTimeoutException) {
            AiResult.Failure("The request timed out. Try again.")
        } catch (e: SSLException) {
            AiResult.Failure("Secure connection failed. Check the provider address and your network.")
        } catch (e: IOException) {
            AiResult.Failure("Network error. Check your connection and try again.")
        } catch (e: Exception) {
            AiResult.Failure("Unexpected error: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private suspend fun callGemini(config: AiProviderConfig, system: String, user: String): AiResult {
        val response = api.gemini(
            buildGeminiUrl(config),
            GeminiRequest(
                systemInstruction = GeminiSystemInstruction(listOf(GeminiPart(system))),
                contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(user))))
            )
        )
        if (!response.isSuccessful) {
            val detail = providerErrorDetail(response.errorBody()?.string())
            return AiResult.Failure(httpErrorMessage(response.code(), detail))
        }
        val body = response.body()
        val text = parseGeminiResponse(body)
        if (!text.isNullOrBlank()) return AiResult.Success(text)
        val blocked = body?.promptFeedback?.blockReason
        return AiResult.Failure(
            if (!blocked.isNullOrBlank()) {
                "The provider blocked this text ($blocked). Try different text."
            } else {
                "The provider returned an empty response. Try again."
            }
        )
    }

    private suspend fun callChat(config: AiProviderConfig, system: String, user: String): AiResult {
        val url = buildChatUrl(config)
        if (url.isBlank()) {
            return AiResult.Failure("Set the API base URL in the NOVA app under AI settings.")
        }
        val model = config.model.ifBlank { config.provider.defaultModel }
        if (model.isBlank()) {
            return AiResult.Failure("Set a model name in the NOVA app under AI settings.")
        }
        val response = api.chat(
            url,
            "Bearer ${config.apiKey}",
            ChatRequest(
                model = model,
                messages = listOf(
                    ChatMessage("system", system),
                    ChatMessage("user", user)
                )
            )
        )
        if (!response.isSuccessful) {
            val detail = providerErrorDetail(response.errorBody()?.string())
            return AiResult.Failure(httpErrorMessage(response.code(), detail))
        }
        val text = parseChatResponse(response.body())
        return if (text.isNullOrBlank()) {
            AiResult.Failure("The provider returned an empty response. Try again.")
        } else {
            AiResult.Success(text)
        }
    }

    private companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(75, TimeUnit.SECONDS)
            .build()
    }
}

private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

internal fun buildGeminiUrl(config: AiProviderConfig): String {
    val base = config.baseUrl.ifBlank { config.provider.baseUrl }.trimEnd('/')
    val model = config.model.ifBlank { config.provider.defaultModel }
    return "$base/v1beta/models/${encode(model)}:generateContent?key=${encode(config.apiKey)}"
}

/**
 * Returns the provider that matches the key format when the user saved a
 * key for the other provider. Returns null when nothing should change.
 */
fun inferProviderFromKey(key: String, current: AiProviderType): AiProviderType? {
    val trimmed = key.trim()
    return when {
        current == AiProviderType.GEMINI && trimmed.startsWith("sk-") -> AiProviderType.OPENAI
        current == AiProviderType.OPENAI && looksLikeGeminiKey(trimmed) -> AiProviderType.GEMINI
        else -> null
    }
}

/** Gemini keys start with "AIza" (classic) or "AQ." (new AI Studio keys). */
internal fun looksLikeGeminiKey(key: String): Boolean =
    key.startsWith("AIza") || key.startsWith("AQ.")

/** Warns when a key looks like it belongs to a different provider. */
internal fun keyProviderMismatch(provider: AiProviderType, apiKey: String): String? {
    val trimmed = apiKey.trim()
    return when {
        provider == AiProviderType.GEMINI && trimmed.startsWith("sk-") ->
            "This key looks like an OpenAI key, but the provider is Google Gemini. Open the NOVA app, choose OpenAI in AI settings, and save the key again."
        provider == AiProviderType.OPENAI && looksLikeGeminiKey(trimmed) ->
            "This key looks like a Google Gemini key, but the provider is OpenAI. Open the NOVA app, choose Google Gemini in AI settings, and save the key again."
        else -> null
    }
}

internal fun buildChatUrl(config: AiProviderConfig): String {
    if (config.provider == AiProviderType.COMPATIBLE && config.baseUrl.isBlank()) return ""
    val base = config.baseUrl.ifBlank { config.provider.baseUrl }.trimEnd('/')
    if (base.endsWith("/chat/completions")) return base
    return "$base/chat/completions"
}

internal fun parseGeminiResponse(body: GeminiResponse?): String? =
    body?.candidates?.firstOrNull()?.content?.parts
        ?.mapNotNull { it.text }
        ?.joinToString("")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

internal fun parseChatResponse(body: ChatResponse?): String? =
    body?.choices?.firstOrNull()?.message?.content
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

internal fun providerErrorDetail(body: String?): String? {
    if (body.isNullOrBlank()) return null
    return runCatching {
        val root = JsonParser.parseString(body).asJsonObject
        root.getAsJsonObject("error")?.get("message")?.asString
    }.getOrNull()?.takeIf { it.isNotBlank() }
}

internal fun httpErrorMessage(code: Int, providerMessage: String?): String {
    val detail = providerMessage
        ?.trim()
        ?.take(160)
        ?.takeIf { it.isNotEmpty() }
        ?.let { " ($it)" }
        ?: ""
    if (code == 429 && isNoCreditError(providerMessage)) {
        return "No credits left in your provider account. Add billing credits to your provider account, or use Google Gemini (free tier) in AI settings."
    }
    return when (code) {
        400 -> "Bad request (HTTP 400)$detail. Check the model name and your text."
        401, 403 -> "The API key was rejected by the provider (HTTP $code)$detail. Check the key in the NOVA app under AI settings."
        404 -> "Model or endpoint not found (HTTP 404)$detail. Check the model name."
        429 -> "Rate limit reached (HTTP 429)$detail. Wait a minute and try again."
        in 500..599 -> "The provider had a server error (HTTP $code). Try again later."
        else -> "Provider error (HTTP $code)$detail."
    }
}

internal fun isNoCreditError(providerMessage: String?): Boolean {
    val text = providerMessage?.lowercase().orEmpty()
    return text.contains("no credits") ||
        text.contains("insufficient_quota") ||
        text.contains("insufficient quota") ||
        text.contains("credit_balance") ||
        text.contains("credit balance") ||
        text.contains("billing")
}
