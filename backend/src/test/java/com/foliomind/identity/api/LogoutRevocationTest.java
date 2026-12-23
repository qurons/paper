package com.foliomind.identity.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LogoutRevocationTest {

    @Autowired MockMvc mvc;

    private final String jti = "jti-" + System.nanoTime();

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder asJwt(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req) {
        return req.with(jwt().jwt(j -> j.claim("jti", jti)
                .subject("logout-user-" + System.nanoTime())
                .expiresAt(Instant.now().plusSeconds(3600))));
    }

    @Test
    void tokenWorksBeforeLogoutAndIsRejectedAfter() throws Exception {
        mvc.perform(asJwt(get("/api/v1/me")))
                .andExpect(status().isOk());

        mvc.perform(asJwt(post("/api/v1/auth/logout")))
                .andExpect(status().isNoContent());

        // Same (still unexpired) token is now revoked.
        mvc.perform(asJwt(get("/api/v1/me")))
                .andExpect(status().isUnauthorized());
    }
}
