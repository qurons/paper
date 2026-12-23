package com.foliomind.feature.assistant

import com.foliomind.core.network.AskRequest
import com.foliomind.core.network.FolioApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatTurn(
    val question: String,
    val answer: String,
    val citations: List<Int>,
    val insufficient: Boolean
)

/** Library-wide assistant: asks questions across the selected documents with page citations. */
class AssistantViewModel(
    private val api: FolioApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {

    private val _turns = MutableStateFlow<List<ChatTurn>>(emptyList())
    val turns: StateFlow<List<ChatTurn>> = _turns.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun ask(documentIds: List<String>, question: String) {
        if (question.isBlank()) return
        scope.launch {
            _busy.value = true; _error.value = null
            runCatching { api.ask(AskRequest(documentIds, question)) }
                .onSuccess { r ->
                    _turns.value = _turns.value + ChatTurn(
                        question = question,
                        answer = r.answer,
                        citations = r.evidence.map { it.page }.distinct().sorted(),
                        insufficient = r.insufficientEvidence
                    )
                }
                .onFailure { _error.value = it.message ?: "Request failed" }
            _busy.value = false
        }
    }
}
