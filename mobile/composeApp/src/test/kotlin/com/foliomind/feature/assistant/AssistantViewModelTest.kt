package com.foliomind.feature.assistant

import com.foliomind.core.network.AskResponse
import com.foliomind.core.network.Evidence
import com.foliomind.core.network.FakeFolioApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest {

    @Test
    fun askAddsTurnWithPageCitations() = runTest {
        val api = FakeFolioApi(
            askResponse = AskResponse(
                answer = "Coverage ends 36 months after purchase.",
                evidence = listOf(Evidence(page = 3), Evidence(page = 5), Evidence(page = 3)),
                insufficientEvidence = false
            )
        )
        val vm = AssistantViewModel(api, this)
        vm.ask(listOf("d1", "d2"), "When does warranty end?")
        advanceUntilIdle()

        val turns = vm.turns.value
        assertEquals(1, turns.size)
        assertEquals(listOf(3, 5), turns[0].citations) // distinct + sorted
        assertFalse(turns[0].insufficient)
        assertEquals(listOf("d1", "d2"), api.lastAsk?.documentIds)
    }

    @Test
    fun blankQuestionIsIgnored() = runTest {
        val api = FakeFolioApi()
        val vm = AssistantViewModel(api, this)
        vm.ask(listOf("d1"), "   ")
        advanceUntilIdle()
        assertEquals(0, vm.turns.value.size)
    }
}
