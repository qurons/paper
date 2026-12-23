package com.foliomind.core.auth

/**
 * OIDC endpoints for the local Keycloak realm, consumed by AppAuth. The emulator reaches the host's
 * Keycloak (published on 8180) via 10.0.2.2. Endpoints follow the Keycloak realm well-known config.
 */
object AuthConfig {
    const val ISSUER = "http://10.0.2.2:8180/realms/foliomind"
    const val CLIENT_ID = "foliomind-mobile"
    const val SCOPE = "openid profile email"
    const val REDIRECT_SCHEME = "io.foliomind.app"
    const val REDIRECT_PATH = "/oauth2redirect"

    val authorizationEndpoint: String get() = "$ISSUER/protocol/openid-connect/auth"
    val tokenEndpoint: String get() = "$ISSUER/protocol/openid-connect/token"
    val redirectUri: String get() = "$REDIRECT_SCHEME:$REDIRECT_PATH"
}
