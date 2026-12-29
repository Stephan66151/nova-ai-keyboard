package com.nova.aikeyboard.ai

/** Groups used by the in-keyboard AI tool picker. */
enum class ToolGroup { WRITE, REPLY, TONE, TRANSLATE }

/** Every AI writing tool. Each one has a real prompt and a real request. */
enum class AiTool(val label: String, val group: ToolGroup) {
    GRAMMAR("Grammar", ToolGroup.WRITE),
    SPELLING("Spelling", ToolGroup.WRITE),
    REWRITE("Rewrite", ToolGroup.WRITE),
    PARAPHRASE("Paraphrase", ToolGroup.WRITE),
    SUMMARIZE("Summarize", ToolGroup.WRITE),
    EXPAND("Expand", ToolGroup.WRITE),
    SHORTEN("Shorten", ToolGroup.WRITE),
    REPLY("AI Reply", ToolGroup.REPLY),

    TONE_PROFESSIONAL("Professional", ToolGroup.TONE),
    TONE_FRIENDLY("Friendly", ToolGroup.TONE),
    TONE_CASUAL("Casual", ToolGroup.TONE),
    TONE_FORMAL("Formal", ToolGroup.TONE),
    TONE_CONFIDENT("Confident", ToolGroup.TONE),
    TONE_POLITE("Polite", ToolGroup.TONE),
    TONE_SIMPLE("Simple", ToolGroup.TONE),
    TONE_NATURAL("Natural", ToolGroup.TONE),

    TANGLISH_TO_ENGLISH("Tanglish → English", ToolGroup.TRANSLATE),
    TAMIL_TO_ENGLISH("Tamil → English", ToolGroup.TRANSLATE),
    ENGLISH_TO_TAMIL("English → Tamil", ToolGroup.TRANSLATE),
    MIXED_TO_ENGLISH("Mixed → English", ToolGroup.TRANSLATE),
    TRANSLATE_TO("Translate to…", ToolGroup.TRANSLATE);

    val isTone: Boolean get() = group == ToolGroup.TONE
}

/** Name shown in the keyboard panel header. */
val AiTool.displayName: String
    get() = if (isTone) "Tone: $label" else label

/** Prompts sent to the AI provider. Only text from an explicit user action is sent. */
object NovaPrompts {

    private const val BASE =
        "You are NOVA, a writing assistant built into an Android keyboard. " +
            "Return only the final text. Do not add explanations, quotes, labels, markdown or notes."

    private val TANGLISH_EXAMPLES = listOf(
        "\"naan inniku college pogala\" -> \"I didn't go to college today.\"",
        "\"nee saptiya\" -> \"Have you eaten?\"",
        "\"enna panra\" -> \"What are you doing?\"",
        "\"unaku enna pudikum\" -> \"What do you like?\"",
        "\"naan konjam late ah varen\" -> \"I'll be a little late.\""
    ).joinToString("\n")

    fun systemFor(tool: AiTool, translateTarget: String? = null): String = BASE + " " + when (tool) {
        AiTool.GRAMMAR ->
            "Correct grammar and spelling mistakes. Keep the meaning, language and tone. Return only the corrected text."
        AiTool.SPELLING ->
            "Correct only the spelling mistakes. Do not change grammar or wording. Return only the corrected text."
        AiTool.REWRITE ->
            "Rewrite the text so it is clearer and flows better. Fix errors. Keep the meaning and the original language. Return only the rewritten text."
        AiTool.PARAPHRASE ->
            "Paraphrase the text with different wording. Keep the same meaning and the original language. Return only the paraphrased text."
        AiTool.SUMMARIZE ->
            "Summarize the text in one or two short sentences. Keep the main points and the original language. Return only the summary."
        AiTool.EXPAND ->
            "Expand the text with useful detail while keeping the same meaning and the original language. Return only the expanded text."
        AiTool.SHORTEN ->
            "Make the text shorter. Keep the main meaning and the original language. Return only the shorter text."
        AiTool.REPLY ->
            "The text is a message the user received. Write one short, natural reply to it. Answer in the same language as the message. Return only the reply."
        AiTool.TANGLISH_TO_ENGLISH ->
            "Translate Tanglish (Tamil written with English letters) into natural, grammatical English. " +
                "Translate the meaning of the whole sentence, not word by word. Preserve the speaker's intent and formality. " +
                "Understand common Tamil abbreviations, slang and mixed English words. Examples:\n" +
                TANGLISH_EXAMPLES + "\nReturn only the English translation."
        AiTool.TAMIL_TO_ENGLISH ->
            "Translate the Tamil text into natural, grammatical English. Preserve the meaning, intent and tone. " +
                "Do not translate word by word. Return only the English translation."
        AiTool.ENGLISH_TO_TAMIL ->
            "Translate the English text into natural Tamil script (தமிழ்). Preserve the meaning and tone. " +
                "Do not use English letters (no Tanglish). Return only the Tamil translation."
        AiTool.MIXED_TO_ENGLISH ->
            "The text mixes Tamil (Tamil script or Tanglish) and English. Translate the whole sentence into natural English. " +
                "Preserve the meaning and intent. Return only the English translation."
        AiTool.TRANSLATE_TO -> translateSystem(translateTarget)
        else ->
            if (tool.isTone) {
                "Rewrite the text in a ${tool.label.lowercase()} tone. Keep the meaning and the original language. Return only the rewritten text."
            } else {
                "Improve the text."
            }
    }

    /** Prompt for the "Translate to any language" tool. Source language is detected by the model. */
    fun translateSystem(targetLanguage: String?): String {
        val target = targetLanguage?.trim()?.takeIf { it.isNotEmpty() } ?: "English"
        return "Detect the source language automatically and translate the text into natural $target. " +
            "Translate the meaning of the whole sentence, not word by word. Preserve the speaker's intent, tone and names. " +
            "Understand romanised Indian languages such as Tanglish and mixed English words. " +
            "If the text is already in $target, return it unchanged. Return only the translation."
    }

    fun userFor(tool: AiTool, input: String): String = "Text:\n$input"

    /**
     * Prompt for NOVA Live Voice. The recognized speech can be in Tamil script,
     * Tanglish or a mix of languages. Translation is done by the provider.
     */
    fun voiceTranslateSystem(sourceLanguage: String?, targetLanguage: String): String {
        val source = sourceLanguage?.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
        val sourceLine = if (source != null) {
            "The speech was recognised as $source. It can also contain Tanglish (Tamil written with English letters) or mixed English words."
        } else {
            "The speech can be in Tamil, English, Tanglish (Tamil written with English letters) or a mix of these."
        }
        return "You are a live speech translator built into an Android keyboard. " +
            "$sourceLine " +
            "Translate the whole sentence into natural $targetLanguage. Translate the meaning, not word by word. " +
            "Keep names, numbers and the speaker's intent. The text comes from speech recognition, so ignore small recognition slips. " +
            "If the text is already in $targetLanguage, return it unchanged. " +
            "Examples:\n\"நான் நாளைக்கு உன்னை சந்திக்கிறேன்.\" -> \"I will meet you tomorrow.\"\n" +
            "\"Na tomorrow school poren.\" -> \"I am going to school tomorrow.\"\n" +
            "Return only the translation. Do not add explanations, quotes, labels, markdown or notes."
    }
}
