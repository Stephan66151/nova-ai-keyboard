package com.nova.aikeyboard.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Real speech-to-text using Android [SpeechRecognizer]. The speech service is
 * supplied by the device (for example the Google app). Nothing is simulated.
 */
class VoiceInputController(context: Context) {

    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var listener: VoiceListener? = null
    private var lastDetectedLanguage: String? = null
    private var currentPartial: String? = null

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    /** Asks for the microphone permission if needed. Returns true when allowed. */
    suspend fun ensurePermission(): Boolean {
        if (appContext.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            return true
        }
        val deferred = VoicePermissionGate.newRequest()
        val intent = Intent(appContext, VoicePermissionActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        val launched = runCatching { appContext.startActivity(intent) }.isSuccess
        if (!launched) {
            VoicePermissionGate.cancel()
            return false
        }
        return withTimeoutOrNull(PERMISSION_TIMEOUT_MS) { deferred.await() } ?: false
    }

    /**
     * Starts listening in [languageTag], for example "en-IN" or "ta-IN".
     * When [autoDetect] is true and the phone runs Android 14 or newer, the
     * recognizer is asked to detect the spoken language itself. The speech
     * service decides if it can do that; [languageTag] is then only a hint.
     */
    fun start(languageTag: String, voiceListener: VoiceListener, autoDetect: Boolean = false) {
        release()
        lastDetectedLanguage = null
        currentPartial = null
        if (!isAvailable) {
            voiceListener.onState(VoiceState.Error(MESSAGE_UNAVAILABLE))
            return
        }
        val created = runCatching { SpeechRecognizer.createSpeechRecognizer(appContext) }.getOrNull()
        if (created == null) {
            voiceListener.onState(VoiceState.Error(MESSAGE_UNAVAILABLE))
            return
        }
        recognizer = created
        listener = voiceListener
        created.setRecognitionListener(Listener())
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            if (autoDetect && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true)
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES,
                    ArrayList(VoiceLanguages.speechTags)
                )
            }
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
        }
        val started = runCatching { created.startListening(intent) }.isSuccess
        if (!started) {
            release()
            voiceListener.onState(VoiceState.Error("Could not start speech recognition. Try again."))
            return
        }
        voiceListener.onState(VoiceState.Listening(null))
    }

    /** Asks the recognizer to finish and return the result. */
    fun stopListening() {
        runCatching { recognizer?.stopListening() }
    }

    /** Stops recognition and drops the recognizer. */
    fun cancel() {
        runCatching { recognizer?.cancel() }
        release()
    }

    private fun release() {
        val current = recognizer
        recognizer = null
        if (current != null) {
            runCatching { current.setRecognitionListener(null) }
            runCatching { current.destroy() }
        }
    }

    private inner class Listener : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            emit(VoiceState.Listening(null))
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            emit(VoiceState.Processing)
        }

        override fun onError(error: Int) {
            emit(VoiceState.Error(voiceErrorMessage(error), error))
            release()
        }

        override fun onResults(results: Bundle?) {
            results?.getString(SpeechRecognizer.DETECTED_LANGUAGE)?.let { lastDetectedLanguage = it }
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (text.isEmpty()) {
                emit(VoiceState.Error("No speech was recognised. Tap the mic and speak again."))
            } else {
                emit(VoiceState.Result(text, lastDetectedLanguage))
            }
            release()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            partialResults?.getString(SpeechRecognizer.DETECTED_LANGUAGE)?.let { lastDetectedLanguage = it }
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
            if (!text.isNullOrEmpty()) {
                currentPartial = text
                emit(VoiceState.Listening(text, lastDetectedLanguage))
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun emit(state: VoiceState) {
        listener?.onState(state)
    }

    companion object {
        const val MESSAGE_UNAVAILABLE =
            "No speech recognition service is available on this device. Install or enable a speech recognition service, such as the Google app."
        private const val PERMISSION_TIMEOUT_MS = 90_000L
    }
}

/** Errors where continuous listening can simply start again without a message. */
fun voiceErrorIsRetryable(code: Int?): Boolean =
    code == SpeechRecognizer.ERROR_NO_MATCH || code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT

/** Turns a [SpeechRecognizer] error code into a clear message. */
fun voiceErrorMessage(error: Int): String = when (error) {
    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check the microphone and try again."
    SpeechRecognizer.ERROR_CLIENT -> "The speech recognizer had a client error. Try again."
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
        "Microphone permission is needed for voice typing. Allow the microphone permission for NOVA."
    SpeechRecognizer.ERROR_NETWORK ->
        "No internet connection. This speech service needs a network connection."
    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout during speech recognition. Try again."
    SpeechRecognizer.ERROR_NO_MATCH -> "No speech was recognised. Tap the mic and speak again."
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "The speech recognizer is busy. Wait a moment and try again."
    SpeechRecognizer.ERROR_SERVER -> "The speech recognition server had an error. Try again later."
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the mic and speak."
    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ->
        "This language is not supported by the speech service on this device."
    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
        "This language is not available in the speech service. Download it in the speech service settings."
    else -> "Speech recognition failed (code $error). Try again."
}
