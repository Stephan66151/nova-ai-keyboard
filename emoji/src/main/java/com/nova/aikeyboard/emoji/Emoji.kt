package com.nova.aikeyboard.emoji

/** Emoji categories shown in the picker. */
enum class EmojiCategory(val label: String, val symbol: String) {
    SMILEYS("Smileys & Emotion", "😀"),
    PEOPLE("People & Body", "👋"),
    ANIMALS("Animals & Nature", "🐻"),
    FOOD("Food & Drink", "🍔"),
    TRAVEL("Travel & Places", "✈️"),
    ACTIVITIES("Activities", "⚽"),
    OBJECTS("Objects", "💡"),
    SYMBOLS("Symbols", "❤️"),
    FLAGS("Flags", "🏁")
}

/**
 * One Unicode emoji with search keywords.
 * [skinTone] is true for emoji where a Fitzpatrick modifier can be added
 * directly after the first code point.
 * [skinVariant] is true for the pre-built skin-tone entries (for example 👍🏻)
 * that come from the official Unicode data.
 */
data class Emoji(
    val value: String,
    val name: String,
    val keywords: String,
    val category: EmojiCategory,
    val skinTone: Boolean = false,
    val skinVariant: Boolean = false
)
