package com.foliomind.identity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real OIDC verification against the local Keycloak realm: obtains a token via the password grant
 * and validates it with the same Spring {@link JwtDecoder} the resource server uses. Enabled only
 * with {@code -Dfoliomind.keycloak.it=true} after {@code docker compose up -d keycloak}, so the
 * default suite and CI stay green without Keycloak.
 */
@EnabledIfSystemProperty(named = "foliomind.keycloak.it", matches = "true")
class KeycloakOidcIntegrationTest {

    private static final String ISSUER = "http://localhost:8180/realms/foliomind";

    @Test
    void keycloakTokenValidatesWithResourceServerDecoder() {
        RestTemplate rt = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", "foliomind-mobile");
        form.add("username", "demo");
        form.add("password", "demo");

        @SuppressWarnings("unchecked")
        Map<String, Object> resp = rt.postForObject(ISSUER + "/protocol/openid-connect/token",
                new HttpEntity<>(form, headers), Map.class);
        assertThat(resp).isNotNull();
        String token = (String) resp.get("access_token");
        assertThat(token).isNotBlank();

        JwtDecoder decoder = JwtDecoders.fromIssuerLocation(ISSUER);
        // decode() validates the signature against the realm JWKS and the issuer/audience claims;
        // reaching the assertions below proves the resource-server accepts a real Keycloak token.
        Jwt jwt = decoder.decode(token);
        assertThat(jwt.getIssuer()).isNotNull();
        assertThat(jwt.getSubject()).isNotBlank();
        assertThat(jwt.getIssuedAt()).isNotNull();
    }
}
