package com.foliomind.feature.reminders

import com.foliomind.core.network.FakeFolioApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RemindersViewModelTest {

    @Test
    fun loadsCreatesAndCompletes() = runTest {
        val api = FakeFolioApi()
        val vm = RemindersViewModel(api, this)
        advanceUntilIdle()
        assertEquals(1, vm.items.value.size)

        vm.create("Pay rent", "2027-02-01T00:00:00Z")
        advanceUntilIdle()
        assertEquals(2, vm.items.value.size)
        assertEquals("Pay rent", api.createdReminder?.title)

        vm.setStatus("r1", "COMPLETED")
        advanceUntilIdle()
        assertTrue(vm.items.value.any { it.id == "r1" && it.status == "COMPLETED" })
    }

    @Test
    fun deleteRemoves() = runTest {
        val api = FakeFolioApi()
        val vm = RemindersViewModel(api, this)
        advanceUntilIdle()

        vm.delete("r1")
        advanceUntilIdle()
        assertTrue(vm.items.value.none { it.id == "r1" })
    }
}
