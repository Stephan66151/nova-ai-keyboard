package com.nova.aikeyboard.data

import kotlinx.coroutines.flow.Flow

/** Single source of truth for keyboard and app settings. */
interface SettingsRepository {
    val settings: Flow<KeyboardSettings>

    /** Reads the current settings, applies [transform] and saves the result. */
    suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings)
}
