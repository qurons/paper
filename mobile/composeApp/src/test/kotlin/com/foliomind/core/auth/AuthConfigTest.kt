package com.foliomind.core.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthConfigTest {

    @Test
    fun endpointsFollowKeycloakRealm() {
        assertTrue(AuthConfig.ISSUER.endsWith("/realms/foliomind"))
        assertEquals(AuthConfig.ISSUER + "/protocol/openid-connect/auth", AuthConfig.authorizationEndpoint)
        assertEquals(AuthConfig.ISSUER + "/protocol/openid-connect/token", AuthConfig.tokenEndpoint)
    }

    @Test
    fun redirectUsesCustomScheme() {
        assertTrue(AuthConfig.redirectUri.startsWith(AuthConfig.REDIRECT_SCHEME))
        assertTrue(AuthConfig.redirectUri.endsWith(AuthConfig.REDIRECT_PATH))
    }
}
