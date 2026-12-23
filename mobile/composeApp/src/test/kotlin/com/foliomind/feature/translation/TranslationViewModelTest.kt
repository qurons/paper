package com.foliomind.feature.translation

import com.foliomind.core.network.FakeFolioApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TranslationViewModelTest {

    @Test
    fun startCreatesJobAndLoadsPages() = runTest {
        val api = FakeFolioApi()
        val vm = TranslationViewModel(api, "doc-1", this)
        vm.start("ru", "LAYOUT_PRESERVING")
        advanceUntilIdle()

        assertEquals("doc-1", api.createTranslationFor)
        assertNotNull(vm.job.value)
        assertEquals("REVIEW_REQUIRED", vm.job.value?.status)
        assertEquals(1, vm.pages.value.size)
        assertEquals("s1", vm.pages.value[0].segments[0].segmentId)
    }

    @Test
    fun correctCallsApiAndRefreshes() = runTest {
        val api = FakeFolioApi()
        val vm = TranslationViewModel(api, "doc-1", this)
        vm.start("ru")
        advanceUntilIdle()

        vm.correct("s1", "Привет мир")
        advanceUntilIdle()

        assertEquals(Triple("tj1", "s1", "Привет мир"), api.correctedSegment)
    }

    @Test
    fun finalizeCompletesJob() = runTest {
        val api = FakeFolioApi()
        val vm = TranslationViewModel(api, "doc-1", this)
        vm.start("ru")
        advanceUntilIdle()

        vm.finalize()
        advanceUntilIdle()

        assertEquals("tj1", api.finalizedJobId)
        assertEquals("COMPLETED", vm.job.value?.status)
    }
}
