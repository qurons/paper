package com.foliomind.feature.translation

import com.foliomind.core.network.FolioApi
import com.foliomind.core.network.TranslationJobDto
import com.foliomind.core.network.TranslationPageDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Drives the document translation flow (docs 25 §6): create job → page preview with segments →
 * correct segments → finalize. Requires TRANSLATION consent (enforced by the backend).
 */
class TranslationViewModel(
    private val api: FolioApi,
    private val documentId: String,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _job = MutableStateFlow<TranslationJobDto?>(null)
    val job: StateFlow<TranslationJobDto?> = _job.asStateFlow()

    private val _pages = MutableStateFlow<List<TranslationPageDto>>(emptyList())
    val pages: StateFlow<List<TranslationPageDto>> = _pages.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun start(targetLanguage: String, mode: String = "LAYOUT_PRESERVING", sourceLanguage: String? = null) {
        if (targetLanguage.isBlank()) { _error.value = "Choose a target language"; return }
        scope.launch {
            _busy.value = true; _error.value = null
            runCatching { api.createTranslation(documentId, targetLanguage, mode, sourceLanguage) }
                .onSuccess {
                    _job.value = it
                    _pages.value = api.getTranslationPages(it.jobId)
                }
                .onFailure { _error.value = it.message ?: "Translation failed" }
            _busy.value = false
        }
    }

    fun correct(segmentId: String, text: String) {
        val jobId = _job.value?.jobId ?: return
        scope.launch {
            _busy.value = true
            runCatching { api.correctSegment(jobId, segmentId, text) }
                .onSuccess { _job.value = it; _pages.value = api.getTranslationPages(jobId) }
                .onFailure { _error.value = it.message ?: "Correction failed" }
            _busy.value = false
        }
    }

    fun finalize() {
        val jobId = _job.value?.jobId ?: return
        scope.launch {
            _busy.value = true
            runCatching { api.finalizeTranslation(jobId) }
                .onSuccess { _job.value = it }
                .onFailure { _error.value = it.message ?: "Finalize failed" }
            _busy.value = false
        }
    }
}
