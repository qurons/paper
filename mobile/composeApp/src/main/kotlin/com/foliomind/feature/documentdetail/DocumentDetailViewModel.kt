package com.foliomind.feature.documentdetail

import com.foliomind.core.network.AskRequest
import com.foliomind.core.network.FolioApi
import com.foliomind.core.network.TagDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Drives the document-detail AI actions (summarize + ask) against the backend. */
class DocumentDetailViewModel(
    private val api: FolioApi,
    private val documentId: String,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {

    private val _summary = MutableStateFlow<String?>(null)
    val summary: StateFlow<String?> = _summary.asStateFlow()

    private val _answers = MutableStateFlow<List<AiAnswer>>(emptyList())
    val answers: StateFlow<List<AiAnswer>> = _answers.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _tags = MutableStateFlow<List<TagDto>>(emptyList())
    val tags: StateFlow<List<TagDto>> = _tags.asStateFlow()

    private val _processing = MutableStateFlow<com.foliomind.core.network.ProcessingStatusDto?>(null)
    val processing: StateFlow<com.foliomind.core.network.ProcessingStatusDto?> = _processing.asStateFlow()

    init {
        loadTags()
        streamProcessing()
    }

    private fun streamProcessing() {
        scope.launch {
            api.streamProcessing(documentId) { _processing.value = it }
        }
    }

    fun loadTags() {
        scope.launch {
            runCatching { api.listTags(documentId) }.onSuccess { _tags.value = it }
        }
    }

    fun addTag(name: String) {
        if (name.isBlank()) return
        scope.launch {
            runCatching { api.addTag(documentId, name.trim()) }.onSuccess { _tags.value = it }
                .onFailure { _error.value = it.message ?: "Failed to add tag" }
        }
    }

    fun removeTag(tagId: String) {
        scope.launch {
            runCatching { api.removeTag(documentId, tagId) }.onSuccess { loadTags() }
                .onFailure { _error.value = it.message ?: "Failed to remove tag" }
        }
    }

    fun summarize() {
        scope.launch {
            _busy.value = true; _error.value = null
            runCatching { api.summarize(documentId) }
                .onSuccess { _summary.value = it.summary }
                .onFailure { _error.value = it.message ?: "Summarize failed" }
            _busy.value = false
        }
    }

    fun ask(question: String) {
        if (question.isBlank()) return
        scope.launch {
            _busy.value = true; _error.value = null
            runCatching { api.ask(AskRequest(listOf(documentId), question)) }
                .onSuccess { r ->
                    val page = r.evidence.firstOrNull()?.page ?: 0
                    val text = if (r.insufficientEvidence)
                        "Not enough information in this document." else r.answer
                    _answers.value = _answers.value + AiAnswer(text, page)
                }
                .onFailure { _error.value = it.message ?: "Ask failed" }
            _busy.value = false
        }
    }
}
