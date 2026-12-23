package com.foliomind.identity.api;

import com.foliomind.identity.application.TokenRevocationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Logout / session revocation (API spec §2, Epic B). Adds the current bearer token's jti to the
 * server-side denylist so it is rejected until it naturally expires.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final TokenRevocationService revocationService;

    public AuthController(TokenRevocationService revocationService) {
        this.revocationService = revocationService;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            revocationService.revoke(jwt.getId(), jwt.getExpiresAt());
        }
    }
}
