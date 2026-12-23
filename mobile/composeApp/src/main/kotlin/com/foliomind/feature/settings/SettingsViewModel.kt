package com.foliomind.feature.settings

import com.foliomind.core.network.ConsentStatus
import com.foliomind.core.network.FolioApi
import com.foliomind.core.network.UsageDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val consent: ConsentStatus = ConsentStatus(),
    val usage: UsageDto? = null,
    val loading: Boolean = true,
    val error: String? = null
)

/** Loads AI/translation consent + usage, and toggles consent (docs 13 §3, FR-014). */
class SettingsViewModel(
    private val api: FolioApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val _accountMessage = MutableStateFlow<String?>(null)
    val accountMessage: StateFlow<String?> = _accountMessage.asStateFlow()

    private val _deletionRequested = MutableStateFlow(false)
    val deletionRequested: StateFlow<Boolean> = _deletionRequested.asStateFlow()

    init { load() }

    fun load() {
        scope.launch {
            runCatching { api.getConsent() to api.getUsage() }
                .onSuccess { (consent, usage) ->
                    _state.value = _state.value.copy(consent = consent, usage = usage, loading = false, error = null)
                }
                .onFailure { _state.value = _state.value.copy(loading = false, error = it.message ?: "Failed to load") }
        }
    }

    fun setAiConsent(granted: Boolean) =
        setConsent("AI_PROCESSING", granted) { it.copy(aiProcessing = granted) }

    fun setTranslationConsent(granted: Boolean) =
        setConsent("TRANSLATION", granted) { it.copy(translation = granted) }

    private fun setConsent(type: String, granted: Boolean, change: (ConsentStatus) -> ConsentStatus) {
        scope.launch {
            val previous = _state.value.consent
            _state.value = _state.value.copy(consent = change(previous), error = null)
            runCatching { api.setConsent(type, granted) }
                .onFailure { _state.value = _state.value.copy(consent = previous, error = it.message ?: "Failed to update") }
        }
    }

    fun exportAccount() {
        scope.launch {
            _accountMessage.value = "Preparing export…"
            runCatching { api.exportAccount() }
                .onSuccess { _accountMessage.value = "Export ready." }
                .onFailure { _accountMessage.value = "Export failed: ${it.message}" }
        }
    }

    fun deleteAccount() {
        scope.launch {
            runCatching { api.deleteAccount() }
                .onSuccess { _deletionRequested.value = true; _accountMessage.value = it.message ?: "Account scheduled for deletion" }
                .onFailure { _accountMessage.value = "Delete failed: ${it.message}" }
        }
    }
}
