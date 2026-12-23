package com.foliomind.feature.search

import com.foliomind.core.UiState
import com.foliomind.core.network.FakeFolioApi
import com.foliomind.core.network.SearchHitDto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @Test
    fun returnsRankedHits() = runTest {
        val api = FakeFolioApi()
        api.searchResults = listOf(
            SearchHitDto(documentId = "1", title = "Car Warranty", matchType = "title"),
            SearchHitDto(documentId = "2", title = "Insurance", matchType = "content", pageNumber = 3)
        )
        val vm = SearchViewModel(api, this)
        vm.search("warranty")
        advanceUntilIdle()

        val s = vm.state.value as UiState.Success
        assertEquals(1, s.data.size)
        assertEquals("1", s.data[0].documentId)
    }

    @Test
    fun blankQueryReturnsEmpty() = runTest {
        val vm = SearchViewModel(FakeFolioApi(), this)
        vm.search("  ")
        advanceUntilIdle()
        val s = vm.state.value as UiState.Success
        assertTrue(s.data.isEmpty())
    }
}
