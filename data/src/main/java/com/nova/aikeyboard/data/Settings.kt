package com.nova.aikeyboard.data

import com.nova.aikeyboard.designsystem.theme.FluidColor
import com.nova.aikeyboard.designsystem.theme.KeyboardTheme

/** Keyboard height preset. It controls the height of each key row. */
enum class KeyboardHeight(val label: String, val rowHeightDp: Int) {
    COMPACT("Compact", 38),
    STANDARD("Standard", 42),
    TALL("Tall", 48)
}

/** Haptic feedback strength for key presses. */
enum class HapticStrength(val label: String, val amplitude: Int, val durationMs: Long) {
    LIGHT("Light", 70, 8),
    MEDIUM("Medium", 150, 12),
    STRONG("Strong", 255, 20)
}

/** What NOVA Live Voice shows for each finalized speech segment. */
enum class VoiceOutputMode(val label: String) {
    ORIGINAL_ONLY("Original"),
    TRANSLATION_ONLY("Translation"),
    BOTH("Both")
}

/** What NOVA Live Voice inserts into the active field. */
enum class VoiceInsertMode(val label: String) {
    ORIGINAL_ONLY("Original"),
    TRANSLATION_ONLY("Translation"),
    BOTH("Both")
}

/** How emoji look inside NOVA's emoji picker. Inserted text is always the real Unicode emoji. */
enum class EmojiStyle(val label: String) {
    IOS("iOS emoji"),
    SYSTEM("System emoji")
}

/** All user settings. Stored with DataStore. API keys are NOT stored here. */
data class KeyboardSettings(
    val theme: KeyboardTheme = KeyboardTheme.NOVA_DARK,
    val customAccent: Long? = null,
    val keyOpacity: Float = 1f,
    val keyCornerRadiusDp: Int = 9,
    val height: KeyboardHeight = KeyboardHeight.STANDARD,
    val hapticsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val keySoundEnabled: Boolean = false,
    val suggestionsEnabled: Boolean = true,
    val showToolbar: Boolean = true,
    val aiEnabled: Boolean = true,
    val aiProviderId: String = "gemini",
    val aiModel: String = "gemini-3.5-flash-lite",
    val aiBaseUrl: String = "",
    val voiceLanguage: String = "en-IN",
    val liveTranslateEnabled: Boolean = true,
    val voiceInputLanguage: String = "auto",
    val voiceTargetLanguage: String = "en",
    val translateTargetLanguage: String = "ta",
    val voiceOutputMode: VoiceOutputMode = VoiceOutputMode.BOTH,
    val voiceInsertMode: VoiceInsertMode = VoiceInsertMode.TRANSLATION_ONLY,
    val voiceFavouriteTargets: Set<String> = emptySet(),
    val voiceRecentTargets: List<String> = emptyList(),
    val emojiStyle: EmojiStyle = EmojiStyle.IOS,
    val fluidColor: FluidColor = FluidColor.AURORA
)
