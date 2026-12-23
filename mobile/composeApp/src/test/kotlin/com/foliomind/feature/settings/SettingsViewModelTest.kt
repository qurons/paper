package com.foliomind.feature.settings

import com.foliomind.core.network.ConsentStatus
import com.foliomind.core.network.FakeFolioApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @Test
    fun loadsConsentAndUsage() = runTest {
        val api = FakeFolioApi()
        val vm = SettingsViewModel(api, this)
        advanceUntilIdle()

        val s = vm.state.value
        assertFalse(s.loading)
        assertEquals(3L, s.usage?.aiUsedToday)
        assertEquals(20, s.usage?.aiLimitPerDay)
        assertFalse(s.consent.aiProcessing)
    }

    @Test
    fun togglingAiConsentCallsApiAndUpdatesState() = runTest {
        val api = FakeFolioApi()
        val vm = SettingsViewModel(api, this)
        advanceUntilIdle()

        vm.setAiConsent(true)
        advanceUntilIdle()

        assertEquals("AI_PROCESSING" to true, api.lastConsent)
        assertTrue(vm.state.value.consent.aiProcessing)
    }

    @Test
    fun toggleFailureRevertsConsent() = runTest {
        val api = object : FakeFolioApi() {
            override suspend fun setConsent(type: String, granted: Boolean, policyVersion: String) {
                throw java.io.IOException("network down")
            }
        }
        val vm = SettingsViewModel(api, this)
        advanceUntilIdle()

        vm.setAiConsent(true)
        advanceUntilIdle()

        assertFalse(vm.state.value.consent.aiProcessing) // reverted
        assertTrue(vm.state.value.error != null)
    }

    @Test
    fun exportAndDeleteAccount() = runTest {
        val api = FakeFolioApi()
        val vm = SettingsViewModel(api, this)
        advanceUntilIdle()

        vm.exportAccount()
        advanceUntilIdle()
        assertTrue(api.exportCalled)
        assertEquals("Export ready.", vm.accountMessage.value)

        vm.deleteAccount()
        advanceUntilIdle()
        assertTrue(api.deleteCalled)
        assertTrue(vm.deletionRequested.value)
    }
}
