package com.nova.aikeyboard.voice

import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.atomic.AtomicReference

/**
 * Connects the microphone permission request in [VoicePermissionActivity]
 * with the keyboard that is waiting for the answer.
 */
object VoicePermissionGate {

    private val pending = AtomicReference<CompletableDeferred<Boolean>?>(null)

    fun newRequest(): CompletableDeferred<Boolean> {
        val deferred = CompletableDeferred<Boolean>()
        pending.getAndSet(deferred)?.complete(false)
        return deferred
    }

    fun complete(granted: Boolean) {
        pending.getAndSet(null)?.complete(granted)
    }

    fun cancel() {
        pending.getAndSet(null)?.complete(false)
    }
}
