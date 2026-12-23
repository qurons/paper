package com.foliomind.feature.subscription

import com.foliomind.core.network.FakeFolioApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SubscriptionViewModelTest {

    @Test
    fun loadsFreeEntitlement() = runTest {
        val api = FakeFolioApi()
        val vm = SubscriptionViewModel(api, this)
        advanceUntilIdle()
        assertEquals("FREE", vm.entitlement.value?.tier)
        assertFalse(vm.entitlement.value?.adFree ?: true)
    }

    @Test
    fun purchaseGrantsProAdFree() = runTest {
        val api = FakeFolioApi()
        val vm = SubscriptionViewModel(api, this)
        advanceUntilIdle()

        vm.purchase("pro_monthly")
        advanceUntilIdle()

        assertEquals("pro_monthly" to "valid-token", api.verifyFor)
        assertEquals("PRO", vm.entitlement.value?.tier)
        assertTrue(vm.entitlement.value?.adFree ?: false)
    }
}
