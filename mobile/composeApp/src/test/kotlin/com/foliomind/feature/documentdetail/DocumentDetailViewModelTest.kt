package com.foliomind.feature.documentdetail

import com.foliomind.core.network.AskResponse
import com.foliomind.core.network.Evidence
import com.foliomind.core.network.FakeFolioApi
import com.foliomind.core.network.SummaryResponse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentDetailViewModelTest {

    @Test
    fun summarizeSetsSummary() = runTest {
        val api = FakeFolioApi(summary = SummaryResponse(documentId = "d1", summary = "36-month drivetrain cover"))
        val vm = DocumentDetailViewModel(api, "d1", this)
        vm.summarize()
        advanceUntilIdle()

        assertEquals("36-month drivetrain cover", vm.summary.value)
        assertEquals("d1", api.summarizeCalledFor)
    }

    @Test
    fun askAppendsGroundedAnswer() = runTest {
        val api = FakeFolioApi(
            askResponse = AskResponse(answer = "Ends 2027.", evidence = listOf(Evidence(page = 2)))
        )
        val vm = DocumentDetailViewModel(api, "d1", this)
        vm.ask("When does it end?")
        advanceUntilIdle()

        assertEquals(1, vm.answers.value.size)
        assertEquals(2, vm.answers.value[0].page)
    }

    @Test
    fun tagsLoadAddRemove() = runTest {
        val api = FakeFolioApi()
        val vm = DocumentDetailViewModel(api, "d1", this)
        advanceUntilIdle()
        assertEquals(1, vm.tags.value.size)

        vm.addTag("urgent")
        advanceUntilIdle()
        assertTrue(vm.tags.value.any { it.name == "urgent" })

        val id = vm.tags.value.first().id
        vm.removeTag(id)
        advanceUntilIdle()
        assertTrue(vm.tags.value.none { it.id == id })
    }

    @Test
    fun streamsProcessingStatusOnOpen() = runTest {
        val api = FakeFolioApi()
        val vm = DocumentDetailViewModel(api, "d1", this)
        advanceUntilIdle()

        assertEquals("d1", api.streamRequestedFor)
        assertEquals("READY", vm.processing.value?.status)
        assertEquals(100, vm.processing.value?.progress)
    }
}
