package com.foliomind.core.auth

/** Holds the current OIDC tokens. Production should persist via EncryptedSharedPreferences. */
interface TokenStore {
    fun accessToken(): String?
    fun refreshToken(): String?
    fun save(accessToken: String?, refreshToken: String?)
    fun clear()
    fun isAuthenticated(): Boolean = !accessToken().isNullOrBlank()
}

/** Simple in-memory store (dev/tests). Not persisted across process death. */
class InMemoryTokenStore : TokenStore {
    private var access: String? = null
    private var refresh: String? = null

    override fun accessToken(): String? = access
    override fun refreshToken(): String? = refresh

    override fun save(accessToken: String?, refreshToken: String?) {
        access = accessToken
        if (!refreshToken.isNullOrBlank()) refresh = refreshToken
    }

    override fun clear() {
        access = null
        refresh = null
    }
}
