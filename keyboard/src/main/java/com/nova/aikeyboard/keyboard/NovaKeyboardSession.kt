package com.nova.aikeyboard.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nova.aikeyboard.ai.AiProviderConfig
import com.nova.aikeyboard.ai.AiProviderType
import com.nova.aikeyboard.ai.AiResult
import com.nova.aikeyboard.ai.AiService
import com.nova.aikeyboard.ai.AiTool
import com.nova.aikeyboard.ai.displayName
import com.nova.aikeyboard.data.AiHistoryRepository
import com.nova.aikeyboard.data.EmojiUsage
import com.nova.aikeyboard.data.EmojiUsageStore
import com.nova.aikeyboard.data.KeyboardSettings
import com.nova.aikeyboard.data.SecureApiKeyStore
import com.nova.aikeyboard.data.SettingsRepository
import com.nova.aikeyboard.data.VoiceInsertMode
import com.nova.aikeyboard.data.VoiceOutputMode
import com.nova.aikeyboard.designsystem.theme.KeyboardTheme
import com.nova.aikeyboard.emoji.Emoji
import com.nova.aikeyboard.emoji.EmojiCatalog
import com.nova.aikeyboard.voice.LiveVoiceText
import com.nova.aikeyboard.voice.VoiceInputController
import com.nova.aikeyboard.voice.VoiceLanguages
import com.nova.aikeyboard.voice.VoiceListener
import com.nova.aikeyboard.voice.VoiceState
import com.nova.aikeyboard.voice.voiceErrorIsRetryable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Which panel is shown instead of the keys. */
enum class KeyboardPanel { NONE, EMOJI, CLIPBOARD, VOICE, AI, MORE }

/** Which list the AI panel opens with. */
enum class AiChooserKind { ALL, TONE, TRANSLATE }

/** State of the AI panel. */
sealed interface AiUiState {
    data object Idle : AiUiState
    data class Chooser(val kind: AiChooserKind) : AiUiState
    data class Loading(val tool: AiTool, val source: String, val wholeField: Boolean) : AiUiState
    data class Error(
        val message: String,
        val tool: AiTool?,
        val source: String,
        val wholeField: Boolean
    ) : AiUiState
    data class Result(
        val tool: AiTool,
        val source: String,
        val wholeField: Boolean,
        val output: String
    ) : AiUiState
}

/** State of the voice typing panel. */
sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data object RequestingPermission : VoiceUiState
    data class Listening(val partial: String? = null) : VoiceUiState
    data object Processing : VoiceUiState
    data class Inserted(val text: String) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
}

/** State of NOVA Live Voice (speech recognition + live translation). */
sealed interface LiveVoiceUiState {
    data object Idle : LiveVoiceUiState
    data object RequestingPermission : LiveVoiceUiState
    data class Listening(val partial: String? = null, val detectedSource: String? = null) : LiveVoiceUiState
    data class Recognizing(val partial: String? = null, val detectedSource: String? = null) : LiveVoiceUiState
    data class Translating(val original: String, val detectedSource: String? = null) : LiveVoiceUiState
    data class Result(
        val original: String,
        val translated: String?,
        val detectedSource: String?,
        val inserted: Boolean
    ) : LiveVoiceUiState
    data class Error(val message: String, val original: String? = null) : LiveVoiceUiState
}

/**
 * Holds all live state of the keyboard: settings, open panel, AI request,
 * clipboard, voice and emoji usage. It runs only while the IME exists.
 */
class NovaKeyboardSession(
    context: Context,
    val controller: KeyboardController,
    private val editor: TextEditor,
    private val settingsRepository: SettingsRepository,
    private val secureKeyStore: SecureApiKeyStore,
    private val aiService: AiService,
    private val historyRepository: AiHistoryRepository,
    private val emojiUsageStore: EmojiUsageStore,
    private val onHideKeyboard: () -> Unit = {},
    private val onShowKeyboardPicker: () -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val voice = VoiceInputController(appContext)
    private var aiJob: Job? = null
    private var voiceJob: Job? = null

    var settings by mutableStateOf(KeyboardSettings())
        private set
    var panel by mutableStateOf(KeyboardPanel.NONE)
        private set
    var aiState by mutableStateOf<AiUiState>(AiUiState.Idle)
        private set
    var clipboardItems by mutableStateOf<List<String>>(emptyList())
        private set
    var clipboardMessage by mutableStateOf<String?>(null)
        private set
    var voiceState by mutableStateOf<VoiceUiState>(VoiceUiState.Idle)
        private set
    var liveVoiceState by mutableStateOf<LiveVoiceUiState>(LiveVoiceUiState.Idle)
        private set
    var liveVoiceActive by mutableStateOf(false)
        private set
    var liveVoicePaused by mutableStateOf(false)
        private set
    /** True while the user holds the mic button to speak. */
    var holdToSpeakActive by mutableStateOf(false)
        private set
    /** Language switch panel opened and closed by double-tapping the mic button. */
    var voiceLanguageSwitchVisible by mutableStateOf(false)
        private set
    var emojiUsage by mutableStateOf(EmojiUsage())
        private set

    private var voiceFinalizeJob: Job? = null
    private var lastVoiceSegment: String? = null
    private var holdMode = false
    private var holdPressing = false

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
    private val audioManager: AudioManager? by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val soundPool: SoundPool? by lazy {
        runCatching {
            SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
        }.getOrNull()
    }
    private var typewriterSoundId = 0
    private var typewriterSoundLoaded = false

    /** Starts collecting settings and emoji usage. Call from service onCreate. */
    fun start() {
        scope.launch {
            settingsRepository.settings.collect { value ->
                settings = value
                controller.setSuggestionsEnabled(value.suggestionsEnabled)
            }
        }
        scope.launch {
            emojiUsageStore.usage.collect { emojiUsage = it }
        }
    }

    /** Cancels all work. Call from service onDestroy. */
    fun close() {
        cancelVoice()
        aiJob?.cancel()
        scope.cancel()
        runCatching { soundPool?.release() }
        typewriterSoundId = 0
        typewriterSoundLoaded = false
    }

    /** Resets panels when a new input field is connected. */
    fun onInputStarted() {
        closePanel()
    }

    /** Resets panels when the input field is disconnected. */
    fun onInputFinished() {
        closePanel()
    }

    // ---------------------------------------------------------------- feedback

    fun onKeyFeedback() {
        val current = settings
        if (current.hapticsEnabled) {
            runCatching {
                val v = vibrator
                if (v != null && v.hasVibrator()) {
                    v.vibrate(
                        VibrationEffect.createOneShot(
                            current.hapticStrength.durationMs,
                            current.hapticStrength.amplitude
                        )
                    )
                }
            }
        }
        if (current.theme == KeyboardTheme.TYPEWRITER) {
            playTypewriterClick()
        } else if (current.keySoundEnabled) {
            runCatching { audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK) }
        }
    }

    /** Mechanical typewriter click for the Typewriter theme. */
    private fun playTypewriterClick() {
        runCatching {
            val pool = soundPool ?: return
            if (!typewriterSoundLoaded) {
                typewriterSoundId = pool.load(appContext, R.raw.typewriter_key, 1)
                typewriterSoundLoaded = true
            }
            if (typewriterSoundId != 0) {
                pool.play(typewriterSoundId, 1f, 1f, 1, 0, 1f)
            }
        }
    }

    // ------------------------------------------------------------------ panels

    fun togglePanel(target: KeyboardPanel) {
        if (panel == target && target != KeyboardPanel.AI) closePanel() else openPanel(target)
    }

    fun openPanel(target: KeyboardPanel) {
        cancelVoice()
        aiJob?.cancel()
        aiJob = null
        clipboardMessage = null
        voiceLanguageSwitchVisible = false
        when (target) {
            KeyboardPanel.AI -> {
                panel = KeyboardPanel.AI
                aiState = AiUiState.Chooser(AiChooserKind.ALL)
            }
            KeyboardPanel.CLIPBOARD -> {
                panel = KeyboardPanel.CLIPBOARD
                loadClipboard()
            }
            KeyboardPanel.VOICE -> {
                panel = KeyboardPanel.VOICE
                voiceState = VoiceUiState.Idle
            }
            KeyboardPanel.EMOJI -> panel = KeyboardPanel.EMOJI
            KeyboardPanel.MORE -> panel = KeyboardPanel.MORE
            KeyboardPanel.NONE -> closePanel()
        }
    }

    /** Hides the keyboard from the bottom-left chevron. */
    fun hideKeyboard() {
        runCatching { onHideKeyboard() }
    }

    /** Opens the Android keyboard picker from the bottom-right globe icon. */
    fun showKeyboardPicker() {
        runCatching { onShowKeyboardPicker() }
    }

    fun closePanel() {
        cancelVoice()
        aiJob?.cancel()
        aiJob = null
        panel = KeyboardPanel.NONE
        aiState = AiUiState.Idle
        clipboardMessage = null
        voiceLanguageSwitchVisible = false
    }

    fun openAiChooser(kind: AiChooserKind) {
        cancelVoice()
        aiJob?.cancel()
        aiJob = null
        panel = KeyboardPanel.AI
        aiState = AiUiState.Chooser(kind)
    }

    /** Opens the NOVA app, where AI settings, themes and privacy live. */
    fun openNovaApp() {
        val intent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { appContext.startActivity(intent) }
        }
    }

    // ---------------------------------------------------------------------- AI

    fun runAiTool(tool: AiTool) {
        if (!settings.aiEnabled) {
            showAiError(
                "AI features are off. Turn them on in the NOVA app under AI settings.",
                null, "", false
            )
            return
        }
        if (controller.isSensitiveField) {
            showAiError("AI tools are off in password fields.", null, "", false)
            return
        }
        val selected = editor.getSelectedText()?.toString().orEmpty()
        val wholeField = selected.isBlank()
        val source = if (wholeField) editor.getAllText()?.toString().orEmpty() else selected
        if (source.isBlank()) {
            showAiError(
                "Select some text, or type something first. Then try the tool again.",
                null, "", wholeField
            )
            return
        }
        if (source.length > MAX_AI_INPUT_CHARS) {
            showAiError(
                "This text is too long for one AI request. Select a shorter part (up to $MAX_AI_INPUT_CHARS characters).",
                null, "", wholeField
            )
            return
        }
        cancelVoice()
        panel = KeyboardPanel.AI
        aiState = AiUiState.Loading(tool, source, wholeField)
        aiJob?.cancel()
        aiJob = scope.launch {
            val config = loadAiConfig()
            if (config == null) {
                aiState = AiUiState.Error(
                    "AI is not set up yet. Open the NOVA app, go to AI settings, and add your provider and API key.",
                    tool, source, wholeField
                )
                return@launch
            }
            val translateTarget = if (tool == AiTool.TRANSLATE_TO) {
                VoiceLanguages.byCode(settings.translateTargetLanguage).promptName
            } else {
                null
            }
            when (val result = aiService.generate(config, tool, source, translateTarget)) {
                is AiResult.Success -> {
                    aiState = AiUiState.Result(tool, source, wholeField, result.text)
                    runCatching {
                        withContext(Dispatchers.IO) {
                            historyRepository.record(aiToolTitle(tool), config.provider.label, source, result.text)
                        }
                    }
                }
                is AiResult.Failure -> {
                    aiState = AiUiState.Error(result.message, tool, source, wholeField)
                }
            }
        }
    }

    private fun showAiError(message: String, tool: AiTool?, source: String, wholeField: Boolean) {
        cancelVoice()
        aiJob?.cancel()
        panel = KeyboardPanel.AI
        aiState = AiUiState.Error(message, tool, source, wholeField)
    }

    private suspend fun loadAiConfig(): AiProviderConfig? {
        val type = AiProviderType.fromId(settings.aiProviderId)
        val key = withContext(Dispatchers.IO) { secureKeyStore.getKey(type.id) }
        if (key.isNullOrBlank()) return null
        val model = settings.aiModel.ifBlank { type.defaultModel }
        return AiProviderConfig(type, key, model, settings.aiBaseUrl)
    }

    fun cancelAi() {
        aiJob?.cancel()
        aiJob = null
        closePanel()
    }

    fun retryAi() {
        val state = aiState
        if (state is AiUiState.Error && state.tool != null) runAiTool(state.tool)
    }

    /**
     * Inserts the accepted result. For a selection, commitText replaces the
     * selection. For a whole-field result, the whole field is replaced.
     */
    fun acceptAiResult(text: String) {
        val state = aiState as? AiUiState.Result ?: return
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            aiState = AiUiState.Error(
                "The result is empty. Reject it and try again.",
                state.tool, state.source, state.wholeField
            )
            return
        }
        if (state.wholeField) {
            val replaced = editor.replaceAllText(cleaned)
            if (!replaced) editor.commitText(cleaned)
        } else {
            editor.commitText(cleaned)
        }
        closePanel()
        controller.refreshSuggestions()
    }

    fun rejectAiResult() {
        closePanel()
    }

    // --------------------------------------------------------------- clipboard

    private fun loadClipboard() {
        clipboardItems = emptyList()
        clipboardMessage = null
        val manager = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = runCatching { manager?.primaryClip }.getOrNull()
        if (clip == null || clip.itemCount == 0) {
            clipboardMessage = "Clipboard is empty. Copy some text, then open this panel again."
            return
        }
        val items = (0 until clip.itemCount).mapNotNull { index ->
            runCatching { clip.getItemAt(index).coerceToText(appContext)?.toString() }.getOrNull()
        }.map { it.trim() }.filter { it.isNotEmpty() }
        if (items.isEmpty()) {
            clipboardMessage = "The clipboard has no text."
        } else {
            clipboardItems = items
        }
    }

    fun refreshClipboard() {
        loadClipboard()
    }

    fun pasteClipboard(text: String) {
        editor.commitText(text)
        closePanel()
        controller.refreshSuggestions()
    }

    // ------------------------------------------------------------------- voice

    fun startVoiceListening() {
        if (controller.isSensitiveField) {
            panel = KeyboardPanel.VOICE
            voiceState = VoiceUiState.Error("Voice typing is off in password fields.")
            return
        }
        cancelVoice()
        panel = KeyboardPanel.VOICE
        voiceState = VoiceUiState.RequestingPermission
        voiceJob?.cancel()
        voiceJob = scope.launch {
            val granted = voice.ensurePermission()
            if (!granted) {
                voiceState = VoiceUiState.Error(
                    "Microphone permission was not allowed. Voice typing needs the microphone. " +
                        "Allow it in Android Settings > Apps > NOVA > Permissions."
                )
                return@launch
            }
            if (!voice.isAvailable) {
                voiceState = VoiceUiState.Error(VoiceInputController.MESSAGE_UNAVAILABLE)
                return@launch
            }
            voiceState = VoiceUiState.Listening(null)
            voice.start(settings.voiceLanguage, VoiceListener { state -> onVoiceEngineState(state) })
        }
    }

    private fun onVoiceEngineState(state: VoiceState) {
        when (state) {
            VoiceState.Idle -> voiceState = VoiceUiState.Idle
            is VoiceState.Listening -> voiceState = VoiceUiState.Listening(state.partial)
            VoiceState.Processing -> voiceState = VoiceUiState.Processing
            is VoiceState.Error -> voiceState = VoiceUiState.Error(state.message)
            is VoiceState.Result -> {
                editor.commitText(state.text)
                controller.refreshSuggestions()
                voiceState = VoiceUiState.Inserted(state.text)
            }
        }
    }

    fun stopVoiceListening() {
        runCatching { voice.stopListening() }
    }

    fun setVoiceLanguage(tag: String) {
        scope.launch { settingsRepository.update { it.copy(voiceLanguage = tag) } }
    }

    /** Picks the target language for the "Translate to any language" AI tool. */
    fun setTranslateTargetLanguage(code: String) {
        scope.launch { settingsRepository.update { it.copy(translateTargetLanguage = code) } }
    }

    /** Title shown in the AI panel for a tool. Adds the target for Translate to any language. */
    fun aiToolTitle(tool: AiTool): String =
        if (tool == AiTool.TRANSLATE_TO) {
            "Translate → ${VoiceLanguages.byCode(settings.translateTargetLanguage).label}"
        } else {
            tool.displayName
        }

    private fun cancelVoice() {
        voiceJob?.cancel()
        voiceJob = null
        voiceFinalizeJob?.cancel()
        voiceFinalizeJob = null
        liveVoiceActive = false
        liveVoicePaused = false
        holdMode = false
        holdPressing = false
        holdToSpeakActive = false
        liveVoiceState = LiveVoiceUiState.Idle
        runCatching { voice.cancel() }
        if (panel == KeyboardPanel.VOICE && voiceState !is VoiceUiState.Error) {
            voiceState = VoiceUiState.Idle
        }
    }

    // ---------------------------------------------------------- live voice

    /**
     * Starts NOVA Live Voice: listens, recognises speech, translates it with
     * the configured AI provider when translation is on, and inserts the text
     * into the active field. Never runs in password fields.
     */
    fun startLiveVoice() {
        beginLiveVoice(showPanel = true)
    }

    /**
     * Hold-to-speak: starts listening as soon as the mic button is held down.
     * Call [endHoldToSpeak] when the finger lifts, so the sentence finishes
     * once and is not listened to again.
     */
    fun startHoldToSpeak() {
        if (holdMode && holdPressing) return
        beginLiveVoice(showPanel = false)
        if (liveVoiceActive) {
            holdMode = true
            holdPressing = true
            holdToSpeakActive = true
        }
    }

    /** Finger lifted from the mic button: finish the sentence and insert it once. */
    fun endHoldToSpeak() {
        if (!holdPressing) return
        holdPressing = false
        holdToSpeakActive = false
        if (!liveVoiceActive) {
            holdMode = false
            return
        }
        when (liveVoiceState) {
            LiveVoiceUiState.RequestingPermission -> {
                holdMode = false
                cancelVoice()
            }
            is LiveVoiceUiState.Listening, is LiveVoiceUiState.Recognizing -> {
                runCatching { voice.stopListening() }
            }
            else -> Unit
        }
    }

    /** Double-tap on the mic button opens or closes the language switch panel. */
    fun toggleVoiceLanguageSwitch() {
        voiceLanguageSwitchVisible = !voiceLanguageSwitchVisible
    }

    private fun beginLiveVoice(showPanel: Boolean) {
        if (controller.isSensitiveField) {
            if (showPanel) {
                voiceLanguageSwitchVisible = false
                panel = KeyboardPanel.VOICE
            }
            liveVoiceState = LiveVoiceUiState.Error("Voice typing is off in password fields.")
            return
        }
        cancelVoice()
        if (showPanel) {
            voiceLanguageSwitchVisible = false
            panel = KeyboardPanel.VOICE
        }
        liveVoiceActive = true
        liveVoicePaused = false
        lastVoiceSegment = null
        liveVoiceState = LiveVoiceUiState.RequestingPermission
        voiceJob = scope.launch {
            val granted = voice.ensurePermission()
            if (!liveVoiceActive) return@launch
            if (!granted) {
                liveVoiceActive = false
                holdMode = false
                holdPressing = false
                holdToSpeakActive = false
                liveVoiceState = LiveVoiceUiState.Error(
                    "Microphone permission was not allowed. Voice typing needs the microphone. " +
                        "Allow it in Android Settings > Apps > NOVA > Permissions."
                )
                return@launch
            }
            if (!voice.isAvailable) {
                liveVoiceActive = false
                holdMode = false
                holdPressing = false
                holdToSpeakActive = false
                liveVoiceState = LiveVoiceUiState.Error(VoiceInputController.MESSAGE_UNAVAILABLE)
                return@launch
            }
            if (liveNeedsTranslation()) {
                if (!settings.aiEnabled) {
                    liveVoiceActive = false
                    holdMode = false
                    holdPressing = false
                    holdToSpeakActive = false
                    liveVoiceState = LiveVoiceUiState.Error(
                        "AI tools are off. Turn them on in the NOVA app under AI settings to use live translation."
                    )
                    return@launch
                }
                if (loadAiConfig() == null) {
                    liveVoiceActive = false
                    holdMode = false
                    holdPressing = false
                    holdToSpeakActive = false
                    liveVoiceState = LiveVoiceUiState.Error(
                        "Live translation needs an AI provider. Add your Gemini or OpenAI API key in the NOVA app under AI settings."
                    )
                    return@launch
                }
            }
            startLiveListening()
        }
    }

    private fun liveNeedsTranslation(): Boolean {
        if (!settings.liveTranslateEnabled) return false
        if (settings.voiceOutputMode == VoiceOutputMode.ORIGINAL_ONLY) return false
        val input = settings.voiceInputLanguage
        return input == VoiceLanguages.AUTO || input != settings.voiceTargetLanguage
    }

    private fun startLiveListening() {
        if (!liveVoiceActive || liveVoicePaused) return
        val inputAuto = settings.voiceInputLanguage == VoiceLanguages.AUTO
        val tag = if (inputAuto) {
            settings.voiceLanguage.ifBlank { VoiceLanguages.byCode(settings.voiceTargetLanguage).speechTag }
        } else {
            VoiceLanguages.byCode(settings.voiceInputLanguage).speechTag
        }
        val previousSource = when (val current = liveVoiceState) {
            is LiveVoiceUiState.Listening -> current.detectedSource
            is LiveVoiceUiState.Recognizing -> current.detectedSource
            is LiveVoiceUiState.Result -> current.detectedSource
            else -> null
        }
        if (liveVoiceState !is LiveVoiceUiState.Result && liveVoiceState !is LiveVoiceUiState.Translating) {
            liveVoiceState = LiveVoiceUiState.Listening(null, previousSource)
        }
        voice.start(tag, VoiceListener { state -> onLiveVoiceEngineState(state) }, autoDetect = inputAuto)
    }

    private fun onLiveVoiceEngineState(state: VoiceState) {
        when (state) {
            VoiceState.Idle -> Unit
            is VoiceState.Listening -> {
                val detected = VoiceLanguages.labelForSpeechTag(state.detectedLanguage)
                val current = liveVoiceState
                if (state.partial.isNullOrEmpty() &&
                    (current is LiveVoiceUiState.Result || current is LiveVoiceUiState.Translating)
                ) {
                    // Keep showing the last result while the next phrase starts.
                    return
                }
                val source = detected ?: (current as? LiveVoiceUiState.Listening)?.detectedSource
                liveVoiceState = LiveVoiceUiState.Listening(state.partial, source)
            }
            VoiceState.Processing -> {
                val current = liveVoiceState
                val partial = (current as? LiveVoiceUiState.Listening)?.partial
                val source = (current as? LiveVoiceUiState.Listening)?.detectedSource
                liveVoiceState = LiveVoiceUiState.Recognizing(partial, source)
            }
            is VoiceState.Error -> onLiveVoiceError(state)
            is VoiceState.Result -> {
                val detected = VoiceLanguages.labelForSpeechTag(state.detectedLanguage)
                onLiveVoiceResult(state.text, detected)
            }
        }
    }

    private fun onLiveVoiceError(state: VoiceState.Error) {
        if (holdMode) {
            // Hold-to-speak never loops: one press is one sentence.
            holdMode = false
            holdPressing = false
            holdToSpeakActive = false
            liveVoiceActive = false
            liveVoicePaused = false
            liveVoiceState = LiveVoiceUiState.Error(state.message)
            return
        }
        if (liveVoiceActive && !liveVoicePaused && voiceErrorIsRetryable(state.code)) {
            // No speech in this cycle. Keep listening for the next sentence.
            scope.launch {
                delay(250)
                if (liveVoiceActive && !liveVoicePaused) startLiveListening()
            }
            return
        }
        liveVoiceActive = false
        liveVoicePaused = false
        liveVoiceState = LiveVoiceUiState.Error(state.message)
    }

    private fun onLiveVoiceResult(rawText: String, detectedFromService: String?) {
        val text = rawText.trim()
        if (text.isEmpty()) {
            restartLiveListeningSoon()
            return
        }
        val sourceLabel = detectedFromService ?: VoiceLanguages.detectSourceLabel(text)
        if (LiveVoiceText.isDuplicate(lastVoiceSegment, text)) {
            // The same sentence was already inserted. Never type it twice.
            restartLiveListeningSoon()
            return
        }
        liveVoiceState = LiveVoiceUiState.Translating(text, sourceLabel)
        voiceFinalizeJob?.cancel()
        voiceFinalizeJob = scope.launch {
            var translated: String? = null
            if (liveNeedsTranslation()) {
                if (!settings.aiEnabled) {
                    liveVoiceActive = false
                    liveVoiceState = LiveVoiceUiState.Error(
                        "AI tools are off. Turn them on in the NOVA app under AI settings to use live translation.",
                        text
                    )
                    return@launch
                }
                val config = loadAiConfig()
                if (config == null) {
                    liveVoiceActive = false
                    liveVoiceState = LiveVoiceUiState.Error(
                        "Live translation needs an AI provider. Add your Gemini or OpenAI API key in the NOVA app under AI settings.",
                        text
                    )
                    return@launch
                }
                val target = VoiceLanguages.byCode(settings.voiceTargetLanguage)
                when (val result = aiService.translate(config, text, sourceLabel, target.promptName)) {
                    is AiResult.Success -> translated = result.text
                    is AiResult.Failure -> {
                        liveVoiceActive = false
                        liveVoiceState = LiveVoiceUiState.Error(result.message, text)
                        return@launch
                    }
                }
            }
            lastVoiceSegment = text
            insertLiveVoiceText(text, translated)
            liveVoiceState = LiveVoiceUiState.Result(text, translated, sourceLabel, inserted = true)
            if (holdMode && !holdPressing) {
                holdMode = false
                holdToSpeakActive = false
                liveVoiceActive = false
            } else {
                restartLiveListeningSoon()
            }
        }
    }

    private fun insertLiveVoiceText(original: String, translated: String?) {
        if (controller.isSensitiveField) return
        val outputMode = settings.voiceOutputMode
        val text = when {
            !settings.liveTranslateEnabled || outputMode == VoiceOutputMode.ORIGINAL_ONLY -> original
            outputMode == VoiceOutputMode.TRANSLATION_ONLY -> translated ?: original
            else -> when (settings.voiceInsertMode) {
                VoiceInsertMode.ORIGINAL_ONLY -> original
                VoiceInsertMode.TRANSLATION_ONLY -> translated ?: original
                VoiceInsertMode.BOTH -> LiveVoiceText.buildInsertText(original, translated, true, true)
            }
        }
        val before = editor.getTextBeforeCursor(1)?.toString()
        val toInsert = LiveVoiceText.spaced(before, text)
        if (toInsert.isNotEmpty()) {
            editor.commitText(toInsert)
            controller.refreshSuggestions()
        }
    }

    private fun restartLiveListeningSoon() {
        if (holdMode && !holdPressing) {
            holdMode = false
            holdToSpeakActive = false
            liveVoiceActive = false
            return
        }
        if (!liveVoiceActive || liveVoicePaused) return
        scope.launch {
            delay(250)
            if (liveVoiceActive && !liveVoicePaused) startLiveListening()
        }
    }

    /** Stops microphone capture at once and keeps the panel open. */
    fun stopLiveVoice() {
        cancelVoice()
    }

    /** Stops microphone capture and pauses the live session. */
    fun pauseLiveVoice() {
        if (!liveVoiceActive || liveVoicePaused) return
        liveVoicePaused = true
        runCatching { voice.cancel() }
    }

    fun resumeLiveVoice() {
        if (!liveVoiceActive) {
            startLiveVoice()
            return
        }
        if (!liveVoicePaused) return
        liveVoicePaused = false
        startLiveListening()
    }

    /** Clears the shown texts. Text already inserted in the field stays. */
    fun clearLiveVoice() {
        lastVoiceSegment = null
        voiceFinalizeJob?.cancel()
        voiceFinalizeJob = null
        liveVoiceState = if (liveVoiceActive && !liveVoicePaused) {
            LiveVoiceUiState.Listening(null, null)
        } else {
            LiveVoiceUiState.Idle
        }
    }

    /** Retries the failed translation, or starts listening again. */
    fun retryLiveVoice() {
        val error = liveVoiceState as? LiveVoiceUiState.Error
        val original = error?.original
        if (original.isNullOrBlank()) {
            startLiveVoice()
            return
        }
        if (controller.isSensitiveField) return
        liveVoiceActive = true
        liveVoicePaused = false
        lastVoiceSegment = null
        onLiveVoiceResult(original, null)
    }

    fun setVoiceInputLanguage(code: String) {
        scope.launch { settingsRepository.update { it.copy(voiceInputLanguage = code) } }
    }

    fun setVoiceTargetLanguage(code: String) {
        scope.launch {
            settingsRepository.update { current ->
                val recent = (listOf(code) + current.voiceRecentTargets.filter { it != code && it != VoiceLanguages.AUTO })
                    .take(4)
                current.copy(voiceTargetLanguage = code, voiceRecentTargets = recent)
            }
        }
    }

    fun setVoiceOutputMode(mode: VoiceOutputMode) {
        scope.launch { settingsRepository.update { it.copy(voiceOutputMode = mode) } }
    }

    fun setVoiceInsertMode(mode: VoiceInsertMode) {
        scope.launch { settingsRepository.update { it.copy(voiceInsertMode = mode) } }
    }

    fun setLiveTranslateEnabled(enabled: Boolean) {
        scope.launch { settingsRepository.update { it.copy(liveTranslateEnabled = enabled) } }
    }

    fun toggleVoiceFavouriteTarget(code: String) {
        scope.launch {
            settingsRepository.update { current ->
                val next = if (code in current.voiceFavouriteTargets) {
                    current.voiceFavouriteTargets - code
                } else {
                    current.voiceFavouriteTargets + code
                }
                current.copy(voiceFavouriteTargets = next)
            }
        }
    }

    // ------------------------------------------------------------------- emoji

    fun insertEmoji(emoji: Emoji, toneIndex: Int = emojiUsage.skinTone) {
        val value = if (emoji.skinTone) {
            EmojiCatalog.withSkinTone(emoji.value, toneIndex)
        } else {
            emoji.value
        }
        editor.commitText(value)
        controller.refreshSuggestions()
        scope.launch { emojiUsageStore.recordUse(emoji.value) }
    }

    fun toggleEmojiFavorite(emoji: Emoji) {
        scope.launch { emojiUsageStore.toggleFavorite(emoji.value) }
    }

    fun recordEmojiSearch(query: String) {
        scope.launch { emojiUsageStore.recordSearch(query) }
    }

    fun setEmojiSkinTone(index: Int) {
        scope.launch { emojiUsageStore.setSkinTone(index) }
    }

    companion object {
        const val MAX_AI_INPUT_CHARS = 4000
    }
}
