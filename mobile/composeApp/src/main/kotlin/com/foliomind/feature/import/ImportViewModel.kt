package com.foliomind.feature.import

import com.foliomind.core.network.FolioApi
import com.foliomind.core.network.UploadIntentRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class ImportState {
    object Idle : ImportState()
    data class Uploading(val fileName: String) : ImportState()
    data class Success(val documentId: String) : ImportState()
    data class Error(val message: String) : ImportState()
}

/** Live processing progress streamed from the backend SSE endpoint. */
data class ImportProgress(val percent: Int, val status: String, val done: Boolean)

/**
 * Import flow (docs 03 §6, 10 §2): create upload intent → PUT bytes to the short-lived presigned
 * URL → mark upload complete (queues OCR) → stream processing progress via SSE.
 */
class ImportViewModel(
    private val api: FolioApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _state = MutableStateFlow<ImportState>(ImportState.Idle)
    val state: StateFlow<ImportState> = _state.asStateFlow()

    private val _progress = MutableStateFlow<ImportProgress?>(null)
    val progress: StateFlow<ImportProgress?> = _progress.asStateFlow()

    fun import(fileName: String, contentType: String, bytes: ByteArray) {
        if (fileName.isBlank() || bytes.isEmpty()) {
            _state.value = ImportState.Error("No file selected")
            return
        }
        scope.launch {
            _state.value = ImportState.Uploading(fileName)
            _progress.value = null
            runCatching {
                val intent = api.createUploadIntent(
                    UploadIntentRequest(fileName, contentType, bytes.size.toLong(), null)
                )
                api.putBytes(intent.uploadUrl, bytes, contentType)
                api.markUploadComplete(intent.documentId).id
            }.onSuccess {
                _state.value = ImportState.Success(it)
                streamProgress(it)
            }.onFailure { _state.value = ImportState.Error(it.message ?: "Upload failed") }
        }
    }

    private fun streamProgress(documentId: String) {
        scope.launch {
            api.streamProcessing(documentId) { dto ->
                _progress.value = ImportProgress(dto.progress, dto.status, dto.terminal)
            }
        }
    }

    fun reset() { _state.value = ImportState.Idle; _progress.value = null }
}
