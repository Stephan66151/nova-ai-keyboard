package com.nova.aikeyboard.voice

/** One language offered by NOVA Live Voice for input and as a target. */
data class VoiceLanguage(
    val code: String,
    val label: String,
    val speechTag: String,
    val promptName: String
)

/**
 * Languages known to NOVA Live Voice.
 *
 * Translation uses the configured AI provider, which supports all of these.
 * Speech recognition uses the phone's own speech service. A language works
 * for speech only when that service has the language installed. If the
 * service cannot handle a language it reports an error with a clear message.
 */
object VoiceLanguages {

    const val AUTO = "auto"
    const val AUTO_LABEL = "Auto detect"

    val all: List<VoiceLanguage> = listOf(
        VoiceLanguage("en", "English", "en-IN", "English"),
        VoiceLanguage("ta", "Tamil", "ta-IN", "Tamil"),
        VoiceLanguage("hi", "Hindi", "hi-IN", "Hindi"),
        VoiceLanguage("te", "Telugu", "te-IN", "Telugu"),
        VoiceLanguage("ml", "Malayalam", "ml-IN", "Malayalam"),
        VoiceLanguage("kn", "Kannada", "kn-IN", "Kannada"),
        VoiceLanguage("bn", "Bengali", "bn-IN", "Bengali"),
        VoiceLanguage("mr", "Marathi", "mr-IN", "Marathi"),
        VoiceLanguage("ja", "Japanese", "ja-JP", "Japanese"),
        VoiceLanguage("ko", "Korean", "ko-KR", "Korean"),
        VoiceLanguage("th", "Thai", "th-TH", "Thai"),
        VoiceLanguage("zh", "Chinese", "zh-CN", "Chinese (Simplified)"),
        VoiceLanguage("fr", "French", "fr-FR", "French"),
        VoiceLanguage("es", "Spanish", "es-ES", "Spanish"),
        VoiceLanguage("de", "German", "de-DE", "German"),
        VoiceLanguage("ar", "Arabic", "ar-SA", "Arabic"),
        VoiceLanguage("gu", "Gujarati", "gu-IN", "Gujarati"),
        VoiceLanguage("pa", "Punjabi", "pa-IN", "Punjabi"),
        VoiceLanguage("or", "Odia", "or-IN", "Odia"),
        VoiceLanguage("ur", "Urdu", "ur-PK", "Urdu"),
        VoiceLanguage("ne", "Nepali", "ne-NP", "Nepali"),
        VoiceLanguage("si", "Sinhala", "si-LK", "Sinhala"),
        VoiceLanguage("id", "Indonesian", "id-ID", "Indonesian"),
        VoiceLanguage("ms", "Malay", "ms-MY", "Malay"),
        VoiceLanguage("vi", "Vietnamese", "vi-VN", "Vietnamese"),
        VoiceLanguage("fil", "Filipino", "fil-PH", "Filipino"),
        VoiceLanguage("tr", "Turkish", "tr-TR", "Turkish"),
        VoiceLanguage("ru", "Russian", "ru-RU", "Russian"),
        VoiceLanguage("uk", "Ukrainian", "uk-UA", "Ukrainian"),
        VoiceLanguage("pl", "Polish", "pl-PL", "Polish"),
        VoiceLanguage("nl", "Dutch", "nl-NL", "Dutch"),
        VoiceLanguage("pt", "Portuguese", "pt-BR", "Portuguese"),
        VoiceLanguage("it", "Italian", "it-IT", "Italian"),
        VoiceLanguage("el", "Greek", "el-GR", "Greek"),
        VoiceLanguage("he", "Hebrew", "he-IL", "Hebrew"),
        VoiceLanguage("fa", "Persian", "fa-IR", "Persian"),
        VoiceLanguage("sv", "Swedish", "sv-SE", "Swedish"),
        VoiceLanguage("cs", "Czech", "cs-CZ", "Czech"),
        VoiceLanguage("ro", "Romanian", "ro-RO", "Romanian"),
        VoiceLanguage("sw", "Swahili", "sw-KE", "Swahili")
    )

    /** BCP-47 tags passed to the speech recognizer when auto detect is on. */
    val speechTags: List<String> = all.map { it.speechTag }

    fun byCode(code: String): VoiceLanguage = all.firstOrNull { it.code == code } ?: all.first()

    /** Finds the display label for a BCP-47 tag reported by the recognizer. */
    fun labelForSpeechTag(tag: String?): String? {
        if (tag.isNullOrBlank()) return null
        val normalized = tag.replace('_', '-').lowercase()
        val base = normalized.substringBefore('-')
        return all.firstOrNull {
            val candidate = it.speechTag.lowercase()
            candidate == normalized || candidate.substringBefore('-') == base
        }?.label
    }

    private val TAMIL_SCRIPT = Regex("[\\u0B80-\\u0BFF]")

    private val TANGLISH_HINTS = setOf(
        "naan", "nee", "neenga", "enaku", "unaku", "avan", "aval", "namma", "enna", "yenna",
        "epdi", "eppadi", "panra", "pannu", "panna", "poren", "varen", "pora", "poga",
        "irukku", "iruku", "iruka", "illa", "illai", "venum", "vendum", "pudikum", "pidikum",
        "nalaiku", "inniku", "inaiku", "veedu", "romba", "konjam", "seri", "aama", "kooda",
        "kuda", "maadhiri", "mathiri", "vanakkam", "nandri", "thaan", "dhaan", "saptiya",
        "saaptiya", "poyi", "vandhu", "sollu", "sollunga", "kelu", "paaru", "paathu"
    )

    /**
     * Guesses the spoken language label from the recognized text.
     * Used when the speech service does not report a detected language.
     */
    fun detectSourceLabel(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        if (TAMIL_SCRIPT.containsMatchIn(trimmed)) return "Tamil"
        val words = Regex("[A-Za-z']+").findAll(trimmed)
            .map { it.value.lowercase().trim('\'') }
            .filter { it.isNotEmpty() }
            .toList()
        if (words.any { it in TANGLISH_HINTS }) return "Tanglish"
        if (words.isNotEmpty()) return "English"
        return null
    }
}
