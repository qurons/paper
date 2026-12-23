package com.foliomind.feature.subscription

import com.foliomind.core.network.EntitlementDto
import com.foliomind.core.network.FolioApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Subscription/paywall state (docs 30): loads the server-authoritative entitlement, purchases a
 * store product (verified by the backend), and restores purchases. The app is never the source of
 * truth for paid status.
 */
class SubscriptionViewModel(
    private val api: FolioApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _entitlement = MutableStateFlow<EntitlementDto?>(null)
    val entitlement: StateFlow<EntitlementDto?> = _entitlement.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init { load() }

    fun load() {
        scope.launch {
            runCatching { api.getEntitlements() }
                .onSuccess { _entitlement.value = it; _error.value = null }
                .onFailure { _error.value = it.message ?: "Failed to load subscription" }
        }
    }

    fun purchase(productId: String, token: String = "valid-token") {
        scope.launch {
            _busy.value = true; _error.value = null
            runCatching { api.verifyPurchase(productId, token) }
                .onSuccess { _entitlement.value = it }
                .onFailure { _error.value = it.message ?: "Purchase failed" }
            _busy.value = false
        }
    }

    fun restore() {
        scope.launch {
            _busy.value = true; _error.value = null
            runCatching { api.restore() }
                .onSuccess { _entitlement.value = it }
                .onFailure { _error.value = it.message ?: "Restore failed" }
            _busy.value = false
        }
    }
}
