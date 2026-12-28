package com.nova.aikeyboard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Local emoji usage data. No text keystrokes are stored here. */
data class EmojiUsage(
    val recent: List<String> = emptyList(),
    val favorites: Set<String> = emptySet(),
    val counts: Map<String, Int> = emptyMap(),
    val searches: List<String> = emptyList(),
    val skinTone: Int = 0
)

private val Context.novaEmojiDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_emoji")

private val EKeyRecent = stringPreferencesKey("recent")
private val EKeyCounts = stringPreferencesKey("counts")
private val EKeyFavorites = stringSetPreferencesKey("favorites")
private val EKeySearches = stringPreferencesKey("searches")
private val EKeySkinTone = intPreferencesKey("skin_tone")

class EmojiUsageStore(context: Context) {

    private val dataStore = context.applicationContext.novaEmojiDataStore

    val usage: Flow<EmojiUsage> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toEmojiUsage() }

    suspend fun recordUse(emoji: String) {
        dataStore.edit { preferences ->
            val current = preferences.toEmojiUsage()
            val recent = (listOf(emoji) + current.recent.filter { it != emoji }).take(MAX_RECENT)
            val counts = current.counts.toMutableMap()
            counts[emoji] = (counts[emoji] ?: 0) + 1
            val trimmed = if (counts.size > MAX_COUNTED) {
                counts.entries.sortedByDescending { it.value }.take(MAX_COUNTED).associate { it.key to it.value }
            } else {
                counts
            }
            preferences[EKeyRecent] = recent.joinToString("\n")
            preferences[EKeyCounts] = trimmed.entries.joinToString("\n") { "${it.key}\t${it.value}" }
        }
    }

    suspend fun toggleFavorite(emoji: String) {
        dataStore.edit { preferences ->
            val favorites = preferences[EKeyFavorites]?.toMutableSet() ?: mutableSetOf()
            if (!favorites.add(emoji)) {
                favorites.remove(emoji)
            }
            preferences[EKeyFavorites] = favorites
        }
    }

    suspend fun recordSearch(query: String) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return
        dataStore.edit { preferences ->
            val current = preferences.toEmojiUsage()
            val searches = (listOf(cleaned) + current.searches.filter { it != cleaned }).take(MAX_SEARCHES)
            preferences[EKeySearches] = searches.joinToString("\n")
        }
    }

    suspend fun setSkinTone(index: Int) {
        dataStore.edit { preferences ->
            preferences[EKeySkinTone] = index.coerceIn(0, 5)
        }
    }

    private companion object {
        const val MAX_RECENT = 30
        const val MAX_COUNTED = 100
        const val MAX_SEARCHES = 10
    }
}

private fun Preferences.toEmojiUsage(): EmojiUsage {
    val recent = this[EKeyRecent]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
    val counts = this[EKeyCounts]?.split("\n")?.mapNotNull { line ->
        val parts = line.split("\t")
        if (parts.size == 2 && parts[0].isNotEmpty()) {
            parts[0] to (parts[1].toIntOrNull() ?: 0)
        } else {
            null
        }
    }?.toMap() ?: emptyMap()
    val favorites = this[EKeyFavorites] ?: emptySet()
    val searches = this[EKeySearches]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
    val skinTone = (this[EKeySkinTone] ?: 0).coerceIn(0, 5)
    return EmojiUsage(
        recent = recent,
        favorites = favorites,
        counts = counts,
        searches = searches,
        skinTone = skinTone
    )
}
