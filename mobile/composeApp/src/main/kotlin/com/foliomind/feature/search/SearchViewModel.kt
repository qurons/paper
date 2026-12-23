package com.foliomind.feature.search

import com.foliomind.core.UiState
import com.foliomind.core.network.FolioApi
import com.foliomind.core.network.SearchHitDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Server-side library search (title + content, ranked) — docs 26 §4.6. */
class SearchViewModel(
    private val api: FolioApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _state = MutableStateFlow<UiState<List<SearchHitDto>>>(UiState.Success(emptyList()))
    val state: StateFlow<UiState<List<SearchHitDto>>> = _state.asStateFlow()

    private var job: Job? = null

    fun search(query: String) {
        if (query.isBlank()) { _state.value = UiState.Success(emptyList()); return }
        job?.cancel()
        job = scope.launch {
            _state.value = UiState.Loading
            runCatching { api.search(query) }
                .onSuccess { _state.value = UiState.Success(it) }
                .onFailure { _state.value = UiState.Error(it.message ?: "Search failed") }
        }
    }
}
