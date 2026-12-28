package com.nova.aikeyboard.translation

/** Translation directions offered by the NOVA Translate tool. */
enum class TranslationDirection(val label: String, val description: String) {
    TANGLISH_TO_ENGLISH("Tanglish → English", "Tamil written in English letters to natural English"),
    TAMIL_TO_ENGLISH("Tamil → English", "Tamil script to natural English"),
    ENGLISH_TO_TAMIL("English → Tamil", "English to Tamil script"),
    MIXED_TO_ENGLISH("Mixed → English", "Mixed Tamil and English to natural English")
}

/**
 * Detects which translation direction fits the text best.
 *
 * Tanglish is Tamil written with English letters. The detector looks for
 * common romanised Tamil words, Tamil script characters and common English
 * words. The AI model does the real translation; this only picks a default.
 */
object TanglishDetector {

    private val TAMIL_SCRIPT = Regex("[\\u0B80-\\u0BFF]")

    private val TANGLISH_WORDS = setOf(
        "naan", "nee", "neenga", "ninga", "enaku", "unaku", "avan", "aval", "avanga", "namma",
        "enna", "yenna", "epdi", "eppadi", "epo", "eppo", "enga", "yenga", "ethu", "edhu", "yaaru",
        "panra", "panreenga", "pannu", "panna", "pannunga", "poren", "varen", "poren", "pora", "poga",
        "pogala", "pogalam", "vandhu", "poyi", "vaanga", "vanga", "saptiya", "saaptiya", "saapta",
        "sapadu", "saapadu", "than", "thaan", "dhaan", "irukku", "iruku", "iruka", "irundhu", "illa",
        "illai", "illaya", "pudikum", "pidikum", "pudichadhu", "venum", "vendum", "vendaam", "mudiyala",
        "theriyala", "theriyum", "puriyala", "puriyum", "vanakkam", "nandri", "konjam", "romba",
        "inniku", "inaiku", "nalaiku", "nethu", "kalyana", "kalyanam", "velai", "veedu", "thanni",
        "pasi", "thookam", "kadhal", "kadhala", "machan", "machaan", "da", "di", "seri", "aama",
        "aam", "sollu", "sollunga", "kelu", "paaru", "paathu", "paapom", "vazhkai", "vittu", "vittu",
        "siru", "periya", "nalla", "nallavey", "nallave", "kudu", "kudunga", "sethu", "sethudhu",
        "munnadi", "pinnaadi", "kooda", "kuda", "maadhiri", "mathiri", "pothum", "podhum"
    )

    private val ENGLISH_WORDS = setOf(
        "the", "is", "are", "am", "was", "were", "be", "been", "i", "you", "he", "she", "it", "we",
        "they", "and", "or", "but", "to", "of", "in", "on", "at", "for", "with", "from", "this",
        "that", "these", "those", "have", "has", "had", "do", "does", "did", "will", "would",
        "can", "could", "should", "what", "how", "why", "when", "where", "who", "my", "your", "his",
        "her", "our", "their", "not", "didn't", "don't", "doesn't", "won't", "can't", "today",
        "tomorrow", "yesterday", "college", "office", "school", "go", "going", "went", "come",
        "coming", "late", "please", "thanks", "thank", "hello", "hi", "yes", "no", "message",
        "meeting", "work", "home", "good", "morning", "night", "love", "like", "want", "need"
    )

    private val WORD = Regex("[A-Za-z']+")

    fun hasTamilScript(text: String): Boolean = TAMIL_SCRIPT.containsMatchIn(text)

    private fun tokens(text: String): List<String> =
        WORD.findAll(text)
            .map { it.value.lowercase().trim('\'') }
            .filter { it.isNotEmpty() }
            .toList()

    fun tanglishWordCount(text: String): Int =
        tokens(text).count { it in TANGLISH_WORDS }

    fun englishWordCount(text: String): Int =
        tokens(text).count { it in ENGLISH_WORDS && it !in TANGLISH_WORDS }

    /** Picks the most likely translation direction for [text]. */
    fun detect(text: String): TranslationDirection {
        val script = hasTamilScript(text)
        val tanglish = tanglishWordCount(text)
        val english = englishWordCount(text)
        return when {
            script && tanglish > 0 -> TranslationDirection.MIXED_TO_ENGLISH
            script -> TranslationDirection.TAMIL_TO_ENGLISH
            tanglish > 0 && tanglish >= english -> TranslationDirection.TANGLISH_TO_ENGLISH
            english > 0 -> TranslationDirection.ENGLISH_TO_TAMIL
            else -> TranslationDirection.TANGLISH_TO_ENGLISH
        }
    }
}
