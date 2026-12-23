package com.foliomind.core.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenStoreTest {

    @Test
    fun saveAndAccess() {
        val store = InMemoryTokenStore()
        assertFalse(store.isAuthenticated())
        store.save("access-1", "refresh-1")
        assertEquals("access-1", store.accessToken())
        assertEquals("refresh-1", store.refreshToken())
        assertTrue(store.isAuthenticated())
    }

    @Test
    fun clearRemovesTokens() {
        val store = InMemoryTokenStore()
        store.save("a", "r")
        store.clear()
        assertNull(store.accessToken())
        assertFalse(store.isAuthenticated())
    }

    @Test
    fun saveKeepsExistingRefreshWhenBlank() {
        val store = InMemoryTokenStore()
        store.save("a1", "r1")
        store.save("a2", null)
        assertEquals("a2", store.accessToken())
        assertEquals("r1", store.refreshToken())
    }
}
