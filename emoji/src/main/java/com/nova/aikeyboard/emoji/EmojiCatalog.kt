package com.nova.aikeyboard.emoji

/**
 * Official Unicode emoji database, built from the Unicode emoji-test.txt file
 * (Emoji 18.0, 3,963 fully-qualified emoji) with keyword search, category
 * lookup and skin tone support.
 *
 * Artwork is drawn with the bundled iOS 26.4 emoji font (Apple MFFM Color
 * Emoji, from the iOS Emoji Magisk module v26.4 by Keinta15). Selecting an
 * emoji always inserts the real Unicode text.
 */
object EmojiCatalog {

    /** Version of the official Unicode emoji data file used to build the catalog. */
    const val UNICODE_VERSION = "18.0"

    /** Name and version of the bundled artwork pack. */
    const val ARTWORK_PACK = "iOS 26.4 Emoji"

    /** Source of the bundled artwork pack. */
    const val ARTWORK_SOURCE = "iOS Emoji Magisk module v26.4 by Keinta15"

    private const val RESOURCE_PATH = "/emoji/catalog_v18.tsv"

    val all: List<Emoji> by lazy { load() }

    private val byValue: Map<String, Emoji> by lazy { all.associateBy { it.value } }

    /** Swatches for the skin tone selector. Index 0 is the default tone. */
    val skinToneSwatches: List<String> = listOf("✋") + (1..5).map { withSkinTone("✋", it) }

    fun find(value: String): Emoji? = byValue[value]

    /** Emoji for a category grid. Skin-tone variants are picked with the tone selector. */
    fun byCategory(category: EmojiCategory): List<Emoji> =
        all.filter { it.category == category && !it.skinVariant }

    /** Finds emoji whose name or keywords contain every word of [query]. */
    fun search(query: String): List<Emoji> {
        val terms = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (terms.isEmpty()) return emptyList()
        return all
            .filter { emoji ->
                val haystack = emoji.name + " " + emoji.keywords
                terms.all { haystack.contains(it) }
            }
            .sortedBy { emoji -> if (emoji.name.startsWith(terms.first())) 0 else 1 }
    }

    /**
     * Adds a Fitzpatrick skin tone modifier to [value].
     * [toneIndex] 0 means no modifier (default yellow). 1 to 5 are the five tones.
     * Only call this for emoji marked [Emoji.skinTone].
     */
    fun withSkinTone(value: String, toneIndex: Int): String {
        if (toneIndex !in 1..5 || value.isEmpty()) return value
        val modifier = String(Character.toChars(SKIN_TONE_FIRST + toneIndex - 1))
        val firstCodePoint = value.codePointAt(0)
        val firstLength = Character.charCount(firstCodePoint)
        return value.substring(0, firstLength) + modifier + value.substring(firstLength)
    }

    /** Number of fully-qualified emoji loaded from the Unicode data file. */
    val size: Int get() = all.size

    private fun load(): List<Emoji> {
        val stream = EmojiCatalog::class.java.getResourceAsStream(RESOURCE_PATH)
            ?: error("Emoji catalog resource $RESOURCE_PATH is missing")
        val emojis = ArrayList<Emoji>(4000)
        stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            for (line in lines) {
                // Header lines start with "# ". The keycap #️⃣ value starts with "#" too.
                if (line.isEmpty() || line.startsWith("# ")) continue
                val parts = line.split('\t')
                if (parts.size < 6) continue
                val category = runCatching { EmojiCategory.valueOf(parts[3]) }.getOrNull() ?: continue
                emojis += Emoji(
                    value = parts[0],
                    name = parts[1],
                    keywords = parts[2],
                    category = category,
                    skinTone = parts[4] == "1",
                    skinVariant = parts[5] == "1"
                )
            }
        }
        return emojis.distinctBy { it.value }
    }

    private const val SKIN_TONE_FIRST = 0x1F3FB
}
