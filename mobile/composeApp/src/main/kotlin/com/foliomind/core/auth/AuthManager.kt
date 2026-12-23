package com.foliomind.core.auth

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.GrantTypeValues
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenRequest

/**
 * AppAuth-based OIDC login against the Keycloak realm (Authorization Code + PKCE). Uses the public
 * {@code performAuthorizationRequest} flow with a PendingIntent back to the host activity; the
 * returned redirect is routed via [AuthHolder] and exchanged for tokens in [TokenStore].
 */
class AuthManager(context: Context, private val tokenStore: TokenStore) {

    private val appContext = context.applicationContext
    private val service = AuthorizationService(appContext)
    private val config = AuthorizationServiceConfiguration(
        Uri.parse(AuthConfig.authorizationEndpoint),
        Uri.parse(AuthConfig.tokenEndpoint)
    )
    private var inFlight: AuthorizationRequest? = null

    fun start(activity: Activity, onResult: (Boolean) -> Unit) {
        val request = AuthorizationRequest.Builder(
            config, AuthConfig.CLIENT_ID, ResponseTypeValues.CODE, Uri.parse(AuthConfig.redirectUri)
        ).setScope(AuthConfig.SCOPE).build()
        inFlight = request

        AuthHolder.manager = this
        AuthHolder.onResult = onResult

        val callback = PendingIntent.getActivity(
            appContext, 0,
            Intent(appContext, activity.javaClass).apply {
                action = AuthHolder.ACTION
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE
        )
        service.performAuthorizationRequest(request, callback)
    }

    /** Called from MainActivity.onNewIntent when the browser redirects back. */
    fun handleRedirect(intent: Intent?) {
        val request = inFlight
        val response = intent?.let { AuthorizationResponse.fromIntent(it) }
        val error = intent?.let { AuthorizationException.fromIntent(it) }
        if (response == null || error != null || request == null) {
            AuthHolder.deliver(false)
            return
        }
        val tokenRequest = TokenRequest.Builder(config, AuthConfig.CLIENT_ID)
            .setGrantType(GrantTypeValues.AUTHORIZATION_CODE)
            .setCodeVerifier(request.codeVerifier)
            .setAuthorizationCode(response.authorizationCode)
            .setRedirectUri(Uri.parse(AuthConfig.redirectUri))
            .build()
        service.performTokenRequest(tokenRequest) { tokenResponse, tokenError ->
            if (tokenResponse?.accessToken != null && tokenError == null) {
                tokenStore.save(tokenResponse.accessToken, tokenResponse.refreshToken)
                AuthHolder.deliver(true)
            } else {
                AuthHolder.deliver(false)
            }
        }
    }

    fun signOut() {
        tokenStore.clear()
        inFlight = null
    }
}

/** Bridges the AppAuth redirect (delivered to the Activity) back to the in-flight [AuthManager]. */
object AuthHolder {
    const val ACTION = "com.foliomind.AUTH_COMPLETE"
    var manager: AuthManager? = null
    var onResult: ((Boolean) -> Unit)? = null

    fun handleRedirect(intent: Intent?) {
        manager?.handleRedirect(intent) ?: deliver(false)
    }

    fun deliver(success: Boolean) {
        val cb = onResult
        onResult = null
        manager = null
        cb?.invoke(success)
    }
}
