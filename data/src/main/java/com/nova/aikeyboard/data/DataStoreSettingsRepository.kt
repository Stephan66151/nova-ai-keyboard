package com.nova.aikeyboard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nova.aikeyboard.designsystem.theme.FluidColor
import com.nova.aikeyboard.designsystem.theme.KeyboardTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.novaSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_settings")

class DataStoreSettingsRepository(context: Context) : SettingsRepository {

    private val dataStore = context.applicationContext.novaSettingsDataStore

    override val settings: Flow<KeyboardSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toSettings() }

    override suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings) {
        dataStore.edit { preferences ->
            val next = transform(preferences.toSettings())
            preferences.write(next)
        }
    }
}

private object SettingKeys {
    val theme = stringPreferencesKey("theme")
    val customAccent = longPreferencesKey("custom_accent")
    val customAccentSet = booleanPreferencesKey("custom_accent_set")
    val keyOpacity = floatPreferencesKey("key_opacity")
    val cornerRadius = intPreferencesKey("corner_radius_dp")
    val height = stringPreferencesKey("keyboard_height")
    val haptics = booleanPreferencesKey("haptics_enabled")
    val hapticStrength = stringPreferencesKey("haptic_strength")
    val keySound = booleanPreferencesKey("key_sound_enabled")
    val suggestions = booleanPreferencesKey("suggestions_enabled")
    val toolbar = booleanPreferencesKey("toolbar_visible")
    val aiEnabled = booleanPreferencesKey("ai_enabled")
    val aiProvider = stringPreferencesKey("ai_provider_id")
    val aiModel = stringPreferencesKey("ai_model")
    val aiBaseUrl = stringPreferencesKey("ai_base_url")
    val voiceLanguage = stringPreferencesKey("voice_language")
    val liveTranslate = booleanPreferencesKey("live_translate_enabled")
    val voiceInputLanguage = stringPreferencesKey("voice_input_language")
    val voiceTargetLanguage = stringPreferencesKey("voice_target_language")
    val translateTargetLanguage = stringPreferencesKey("translate_target_language")
    val voiceOutputMode = stringPreferencesKey("voice_output_mode")
    val voiceInsertMode = stringPreferencesKey("voice_insert_mode")
    val voiceFavouriteTargets = stringSetPreferencesKey("voice_favourite_targets")
    val voiceRecentTargets = stringPreferencesKey("voice_recent_targets")
    val emojiStyle = stringPreferencesKey("emoji_style")
    val fluidColor = stringPreferencesKey("fluid_color")
}

/** Gemini models that Google no longer offers to new API users. */
private val RetiredGeminiModels = setOf(
    "gemini-2.5-flash",
    "gemini-2.5-pro",
    "gemini-2.0-flash",
    "gemini-2.0-flash-lite",
    "gemini-1.5-flash",
    "gemini-1.5-pro"
)

private fun Preferences.toSettings(): KeyboardSettings {
    val defaults = KeyboardSettings()
    val theme = this[SettingKeys.theme]
        ?.let { name -> KeyboardTheme.entries.firstOrNull { it.name == name } }
        ?: defaults.theme
    val height = this[SettingKeys.height]
        ?.let { name -> KeyboardHeight.entries.firstOrNull { it.name == name } }
        ?: defaults.height
    val strength = this[SettingKeys.hapticStrength]
        ?.let { name -> HapticStrength.entries.firstOrNull { it.name == name } }
        ?: defaults.hapticStrength
    val accentSet = this[SettingKeys.customAccentSet] ?: false
    val providerId = this[SettingKeys.aiProvider] ?: defaults.aiProviderId
    val storedModel = this[SettingKeys.aiModel] ?: defaults.aiModel
    val model = if (providerId == "gemini" && storedModel in RetiredGeminiModels) {
        defaults.aiModel
    } else {
        storedModel
    }
    val outputMode = this[SettingKeys.voiceOutputMode]
        ?.let { name -> VoiceOutputMode.entries.firstOrNull { it.name == name } }
        ?: defaults.voiceOutputMode
    val insertMode = this[SettingKeys.voiceInsertMode]
        ?.let { name -> VoiceInsertMode.entries.firstOrNull { it.name == name } }
        ?: defaults.voiceInsertMode
    val recentTargets = this[SettingKeys.voiceRecentTargets]
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?: emptyList()
    val emojiStyle = this[SettingKeys.emojiStyle]
        ?.let { name -> EmojiStyle.entries.firstOrNull { it.name == name } }
        ?: defaults.emojiStyle
    val fluidColor = this[SettingKeys.fluidColor]
        ?.let { name -> FluidColor.entries.firstOrNull { it.name == name } }
        ?: defaults.fluidColor
    return KeyboardSettings(
        theme = theme,
        customAccent = if (accentSet) this[SettingKeys.customAccent] else null,
        keyOpacity = (this[SettingKeys.keyOpacity] ?: defaults.keyOpacity).coerceIn(0.4f, 1f),
        keyCornerRadiusDp = (this[SettingKeys.cornerRadius] ?: defaults.keyCornerRadiusDp).coerceIn(0, 26),
        height = height,
        hapticsEnabled = this[SettingKeys.haptics] ?: defaults.hapticsEnabled,
        hapticStrength = strength,
        keySoundEnabled = this[SettingKeys.keySound] ?: defaults.keySoundEnabled,
        suggestionsEnabled = this[SettingKeys.suggestions] ?: defaults.suggestionsEnabled,
        showToolbar = this[SettingKeys.toolbar] ?: defaults.showToolbar,
        aiEnabled = this[SettingKeys.aiEnabled] ?: defaults.aiEnabled,
        aiProviderId = providerId,
        aiModel = model,
        aiBaseUrl = this[SettingKeys.aiBaseUrl] ?: defaults.aiBaseUrl,
        voiceLanguage = this[SettingKeys.voiceLanguage] ?: defaults.voiceLanguage,
        liveTranslateEnabled = this[SettingKeys.liveTranslate] ?: defaults.liveTranslateEnabled,
        voiceInputLanguage = this[SettingKeys.voiceInputLanguage] ?: defaults.voiceInputLanguage,
        voiceTargetLanguage = this[SettingKeys.voiceTargetLanguage] ?: defaults.voiceTargetLanguage,
        translateTargetLanguage = this[SettingKeys.translateTargetLanguage] ?: defaults.translateTargetLanguage,
        voiceOutputMode = outputMode,
        voiceInsertMode = insertMode,
        voiceFavouriteTargets = this[SettingKeys.voiceFavouriteTargets] ?: defaults.voiceFavouriteTargets,
        voiceRecentTargets = recentTargets,
        emojiStyle = emojiStyle,
        fluidColor = fluidColor
    )
}

private fun MutablePreferences.write(settings: KeyboardSettings) {
    this[SettingKeys.theme] = settings.theme.name
    val accent = settings.customAccent
    this[SettingKeys.customAccentSet] = accent != null
    if (accent != null) {
        this[SettingKeys.customAccent] = accent
    }
    this[SettingKeys.keyOpacity] = settings.keyOpacity
    this[SettingKeys.cornerRadius] = settings.keyCornerRadiusDp
    this[SettingKeys.height] = settings.height.name
    this[SettingKeys.haptics] = settings.hapticsEnabled
    this[SettingKeys.hapticStrength] = settings.hapticStrength.name
    this[SettingKeys.keySound] = settings.keySoundEnabled
    this[SettingKeys.suggestions] = settings.suggestionsEnabled
    this[SettingKeys.toolbar] = settings.showToolbar
    this[SettingKeys.aiEnabled] = settings.aiEnabled
    this[SettingKeys.aiProvider] = settings.aiProviderId
    this[SettingKeys.aiModel] = settings.aiModel
    this[SettingKeys.aiBaseUrl] = settings.aiBaseUrl
    this[SettingKeys.voiceLanguage] = settings.voiceLanguage
    this[SettingKeys.liveTranslate] = settings.liveTranslateEnabled
    this[SettingKeys.voiceInputLanguage] = settings.voiceInputLanguage
    this[SettingKeys.voiceTargetLanguage] = settings.voiceTargetLanguage
    this[SettingKeys.translateTargetLanguage] = settings.translateTargetLanguage
    this[SettingKeys.voiceOutputMode] = settings.voiceOutputMode.name
    this[SettingKeys.voiceInsertMode] = settings.voiceInsertMode.name
    this[SettingKeys.voiceFavouriteTargets] = settings.voiceFavouriteTargets
    this[SettingKeys.voiceRecentTargets] = settings.voiceRecentTargets.joinToString(",")
    this[SettingKeys.emojiStyle] = settings.emojiStyle.name
    this[SettingKeys.fluidColor] = settings.fluidColor.name
}
