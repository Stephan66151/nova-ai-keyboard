package com.nova.aikeyboard.emoji

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCatalogTest {

    @Test
    fun catalogUsesOfficialUnicodeData() {
        assertEquals("18.0", EmojiCatalog.UNICODE_VERSION)
        assertEquals(3963, EmojiCatalog.size)
        assertEquals("iOS 26.4 Emoji", EmojiCatalog.ARTWORK_PACK)
    }

    @Test
    fun everyCategoryHasEmoji() {
        for (category in EmojiCategory.entries) {
            assertTrue("${category.name} is empty", EmojiCatalog.byCategory(category).isNotEmpty())
        }
    }

    @Test
    fun catalogHasNoDuplicateValues() {
        val values = EmojiCatalog.all.map { it.value }
        assertEquals(values.size, values.distinct().size)
    }

    @Test
    fun gridHidesSkinToneVariantsButDatasetKeepsThem() {
        val gridValues = EmojiCatalog.byCategory(EmojiCategory.PEOPLE).map { it.value }
        assertFalse(gridValues.any { it.contains('\uD83C') && it.endsWith("\uDFFB") })
        assertTrue(EmojiCatalog.all.any { it.skinVariant })
        assertTrue(EmojiCatalog.byCategory(EmojiCategory.PEOPLE).none { it.skinVariant })
    }

    @Test
    fun searchFindsHeartAndSmile() {
        assertTrue(EmojiCatalog.search("heart").any { it.value == "❤️" })
        assertTrue(EmojiCatalog.search("smile").isNotEmpty())
        assertTrue(EmojiCatalog.search("india").any { it.value == "🇮🇳" })
        assertTrue(EmojiCatalog.search("zzzzz").isEmpty())
    }

    @Test
    fun multiCodePointEmojiIsStoredAsOneEntry() {
        val technologist = EmojiCatalog.find("👨‍💻")
        assertNotNull(technologist)
        assertEquals(3, technologist!!.value.codePointCount(0, technologist.value.length))
        assertTrue(technologist.keywords.contains("developer"))
        assertTrue(technologist.skinTone)
    }

    @Test
    fun familyFlagAndKeycapSequencesArePreserved() {
        val family = EmojiCatalog.find("👨‍👩‍👧‍👦")
        assertNotNull(family)
        assertEquals(7, family!!.value.codePointCount(0, family.value.length))
        assertEquals("🇮🇳", EmojiCatalog.find("🇮🇳")?.value)
        assertEquals("❤️", EmojiCatalog.find("❤️")?.value)
        assertEquals("😂", EmojiCatalog.find("😂")?.value)
    }

    @Test
    fun latestUnicodeEmojiAreIncluded() {
        assertTrue(EmojiCatalog.search("leftwards thumb sign").any { it.value == "\uD83E\uDEF9" })
        val newest = EmojiCatalog.search("cracking face").firstOrNull()
        assertNotNull(newest)
    }

    @Test
    fun skinToneModifierIsAppliedAfterFirstCodePoint() {
        assertEquals("👍🏻", EmojiCatalog.withSkinTone("👍", 1))
        assertEquals("👍🏿", EmojiCatalog.withSkinTone("👍", 5))
        assertEquals("👍", EmojiCatalog.withSkinTone("👍", 0))
        assertEquals(2, EmojiCatalog.withSkinTone("👍", 1).codePointCount(0, EmojiCatalog.withSkinTone("👍", 1).length))
    }

    @Test
    fun skinToneKeepsVariationSelectorForHandSigns() {
        val toned = EmojiCatalog.withSkinTone("✌️", 2)
        assertTrue(toned.startsWith("✌"))
        assertTrue(toned.endsWith("\uFE0F"))
        assertTrue(toned.contains("🏼"))
    }

    @Test
    fun skinToneSwatchesHaveSixEntries() {
        assertEquals(6, EmojiCatalog.skinToneSwatches.size)
        assertEquals("✋", EmojiCatalog.skinToneSwatches.first())
    }
}
