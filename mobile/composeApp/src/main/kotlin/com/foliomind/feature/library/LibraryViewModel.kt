package com.foliomind.feature.library

import com.foliomind.core.UiState
import com.foliomind.core.network.FolioApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Loads and refreshes the document library from the backend. */
class LibraryViewModel(
    private val api: FolioApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {

    private val _state = MutableStateFlow<UiState<List<DocumentUiModel>>>(UiState.Loading)
    val state: StateFlow<UiState<List<DocumentUiModel>>> = _state.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    init { refresh() }

    fun setQuery(value: String) { _query.value = value }

    fun refresh() {
        scope.launch {
            _state.value = UiState.Loading
            runCatching { api.listDocuments().map { it.toUiModel() } }
                .onSuccess { _state.value = UiState.Success(it) }
                .onFailure { _state.value = UiState.Error(it.message ?: "Failed to load documents") }
        }
    }
}
