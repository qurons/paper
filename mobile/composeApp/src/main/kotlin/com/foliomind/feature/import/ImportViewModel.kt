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

/**
 * Import flow (docs 03 §6, 10 §2): create upload intent → PUT bytes to the short-lived presigned
 * URL → mark upload complete (queues OCR). The original file is uploaded immutably.
 */
class ImportViewModel(
    private val api: FolioApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _state = MutableStateFlow<ImportState>(ImportState.Idle)
    val state: StateFlow<ImportState> = _state.asStateFlow()

    fun import(fileName: String, contentType: String, bytes: ByteArray) {
        if (fileName.isBlank() || bytes.isEmpty()) {
            _state.value = ImportState.Error("No file selected")
            return
        }
        scope.launch {
            _state.value = ImportState.Uploading(fileName)
            runCatching {
                val intent = api.createUploadIntent(
                    UploadIntentRequest(fileName, contentType, bytes.size.toLong(), null)
                )
                api.putBytes(intent.uploadUrl, bytes, contentType)
                api.markUploadComplete(intent.documentId).id
            }.onSuccess { _state.value = ImportState.Success(it) }
                .onFailure { _state.value = ImportState.Error(it.message ?: "Upload failed") }
        }
    }

    fun reset() { _state.value = ImportState.Idle }
}
