package com.foliomind.feature.reminders

import com.foliomind.core.network.CreateReminderRequest
import com.foliomind.core.network.FolioApi
import com.foliomind.core.network.ReminderDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Reminders list + actions (docs 26 §4.10). Owner-scoped via backend auth. */
class RemindersViewModel(
    private val api: FolioApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _items = MutableStateFlow<List<ReminderDto>>(emptyList())
    val items: StateFlow<List<ReminderDto>> = _items.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init { load() }

    fun load() {
        scope.launch {
            runCatching { api.listReminders() }
                .onSuccess { _items.value = it; _error.value = null }
                .onFailure { _error.value = it.message ?: "Failed to load reminders" }
        }
    }

    fun create(title: String, dueAtIso: String, documentId: String? = null) {
        if (title.isBlank() || dueAtIso.isBlank()) { _error.value = "Title and date required"; return }
        scope.launch {
            _busy.value = true
            runCatching { api.createReminder(CreateReminderRequest(title.trim(), dueAtIso, null, documentId, userConfirmed = true)) }
                .onSuccess { load() }
                .onFailure { _error.value = it.message ?: "Failed to create" }
            _busy.value = false
        }
    }

    fun setStatus(id: String, status: String) {
        scope.launch {
            runCatching { api.updateReminder(id, status) }.onSuccess { load() }.onFailure { _error.value = it.message }
        }
    }

    fun delete(id: String) {
        scope.launch {
            runCatching { api.deleteReminder(id) }.onSuccess { load() }.onFailure { _error.value = it.message }
        }
    }
}
