package com.nova.aikeyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nova.aikeyboard.ai.AiProviderConfig
import com.nova.aikeyboard.ai.AiProviderType
import com.nova.aikeyboard.ai.AiResult
import com.nova.aikeyboard.ai.AiService
import com.nova.aikeyboard.data.AiHistoryEntity
import com.nova.aikeyboard.data.AiHistoryRepository
import com.nova.aikeyboard.data.KeyboardSettings
import com.nova.aikeyboard.data.SecureApiKeyStore
import com.nova.aikeyboard.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface ConnectionStatus {
    data object Idle : ConnectionStatus
    data object Testing : ConnectionStatus
    data class Success(val message: String) : ConnectionStatus
    data class Failure(val message: String) : ConnectionStatus
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val secureKeyStore: SecureApiKeyStore,
    private val historyRepository: AiHistoryRepository,
    private val aiService: AiService
) : ViewModel() {

    val settings: StateFlow<KeyboardSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KeyboardSettings())

    val history: StateFlow<List<AiHistoryEntity>> = historyRepository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var hasKey by mutableStateOf(false)
        private set
    var keyStoreError by mutableStateOf<String?>(null)
        private set
    var keyNotice by mutableStateOf<String?>(null)
        private set
    var connectionStatus by mutableStateOf<ConnectionStatus>(ConnectionStatus.Idle)
        private set

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { current ->
                hasKey = withContext(Dispatchers.IO) { secureKeyStore.hasKey(current.aiProviderId) }
            }
        }
    }

    fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    fun selectProvider(type: AiProviderType) {
        connectionStatus = ConnectionStatus.Idle
        keyStoreError = null
        keyNotice = null
        updateSettings { current ->
            current.copy(
                aiProviderId = type.id,
                aiModel = type.defaultModel,
                aiBaseUrl = if (type == AiProviderType.COMPATIBLE) current.aiBaseUrl else ""
            )
        }
    }

    /**
     * Saves the key. If the key format belongs to the other provider (for
     * example an OpenAI sk- key while Gemini is selected), the provider is
     * switched automatically. [onSaved] runs after a successful save.
     */
    fun saveApiKey(providerId: String, key: String, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            val cleaned = key.trim()
            if (cleaned.isEmpty()) {
                keyStoreError = "Enter an API key first."
                return@launch
            }
            val current = AiProviderType.fromId(providerId)
            val inferred = com.nova.aikeyboard.ai.inferProviderFromKey(cleaned, current)
            val target = inferred ?: current
            if (inferred != null) {
                settingsRepository.update { existing ->
                    existing.copy(
                        aiProviderId = inferred.id,
                        aiModel = inferred.defaultModel,
                        aiBaseUrl = if (inferred == AiProviderType.COMPATIBLE) existing.aiBaseUrl else ""
                    )
                }
            }
            val saved = withContext(Dispatchers.IO) { secureKeyStore.saveKey(target.id, cleaned) }
            if (saved) {
                keyStoreError = null
                connectionStatus = ConnectionStatus.Idle
                keyNotice = if (inferred != null) {
                    "This looks like a ${inferred.label} key. Provider switched to ${inferred.label} and the key is saved."
                } else {
                    "Key saved for ${target.label}."
                }
                hasKey = withContext(Dispatchers.IO) { secureKeyStore.hasKey(target.id) }
                onSaved?.invoke()
            } else {
                keyStoreError = "Could not save the key in Android Keystore on this device."
            }
        }
    }

    fun deleteApiKey(providerId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { secureKeyStore.deleteKey(providerId) }
            connectionStatus = ConnectionStatus.Idle
            keyStoreError = null
            keyNotice = null
            hasKey = withContext(Dispatchers.IO) { secureKeyStore.hasKey(providerId) }
        }
    }

    fun testConnection() {
        connectionStatus = ConnectionStatus.Testing
        keyNotice = null
        viewModelScope.launch {
            // Read the latest saved settings, because saving a key can switch the provider.
            val latest = settingsRepository.settings.first()
            val latestType = AiProviderType.fromId(latest.aiProviderId)
            val latestKey = withContext(Dispatchers.IO) { secureKeyStore.getKey(latestType.id) }
            if (latestKey.isNullOrBlank()) {
                connectionStatus = ConnectionStatus.Failure("No API key saved for ${latestType.label}. Save a key first.")
                return@launch
            }
            val latestConfig = AiProviderConfig(
                provider = latestType,
                apiKey = latestKey,
                model = latest.aiModel.ifBlank { latestType.defaultModel },
                baseUrl = latest.aiBaseUrl
            )
            connectionStatus = when (val result = aiService.testConnection(latestConfig)) {
                is AiResult.Success -> ConnectionStatus.Success(
                    "Connected. Provider replied: ${result.text.take(40)}"
                )
                is AiResult.Failure -> ConnectionStatus.Failure(result.message)
            }
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch { historyRepository.delete(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { historyRepository.clear() }
    }
}
