package com.nova.aikeyboard.voice

/** State reported by [VoiceInputController] while it listens. */
sealed interface VoiceState {
    data object Idle : VoiceState
    data class Listening(val partial: String? = null, val detectedLanguage: String? = null) : VoiceState
    data object Processing : VoiceState
    data class Result(val text: String, val detectedLanguage: String? = null) : VoiceState
    data class Error(val message: String, val code: Int? = null) : VoiceState
}

fun interface VoiceListener {
    fun onState(state: VoiceState)
}
