package com.foliomind.feature.import

import com.foliomind.core.network.FakeFolioApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportViewModelTest {

    @Test
    fun runsIntentPutCompleteFlow() = runTest {
        val api = FakeFolioApi()
        val vm = ImportViewModel(api, this)

        vm.import("warranty.pdf", "application/pdf", ByteArray(1024))
        advanceUntilIdle()

        assertEquals("https://storage.invalid/put/new-doc", api.putUrl)
        assertEquals(1024, api.putSize)
        assertEquals("new-doc", api.completeCalledFor)
        val state = vm.state.value
        assertTrue(state is ImportState.Success)
        assertEquals("new-doc", (state as ImportState.Success).documentId)
    }

    @Test
    fun emptyBytesIsRejected() = runTest {
        val api = FakeFolioApi()
        val vm = ImportViewModel(api, this)
        vm.import("empty.pdf", "application/pdf", ByteArray(0))
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportState.Error)
    }

    @Test
    fun streamsProcessingProgressAfterImport() = runTest {
        val api = FakeFolioApi()
        val vm = ImportViewModel(api, this)
        vm.import("scan.pdf", "application/pdf", ByteArray(512))
        advanceUntilIdle()

        assertTrue(vm.state.value is ImportState.Success)
        assertEquals("new-doc", api.streamRequestedFor)
        val p = vm.progress.value
        assertNotNull(p)
        assertEquals(100, p?.percent)
        assertEquals("READY", p?.status)
        assertTrue(p?.done == true)
    }
}
