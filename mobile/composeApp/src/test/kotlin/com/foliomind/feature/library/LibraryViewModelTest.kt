package com.foliomind.feature.library

import com.foliomind.core.UiState
import com.foliomind.core.network.DocumentDto
import com.foliomind.core.network.FakeFolioApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

    @Test
    fun loadsAndMapsDocuments() = runTest {
        val api = FakeFolioApi(
            documents = listOf(
                DocumentDto(id = "1", title = "Car Warranty", mimeType = "application/pdf", status = "READY"),
                DocumentDto(id = "2", title = "Bill", mimeType = "image/jpeg", status = "PROCESSING")
            )
        )
        val vm = LibraryViewModel(api, this)
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state is UiState.Success)
        val items = (state as UiState.Success).data
        assertEquals(2, items.size)
        assertEquals("PDF", items[0].fileType)
        assertEquals(ProcessingStatus.READY, items[0].status)
        assertEquals("JPG", items[1].fileType)
        assertEquals(ProcessingStatus.PROCESSING, items[1].status)
    }

    @Test
    fun surfacesLoadError() = runTest {
        val api = FakeFolioApi(listError = IOException("offline"))
        val vm = LibraryViewModel(api, this)
        advanceUntilIdle()

        assertTrue(vm.state.value is UiState.Error)
    }
}
