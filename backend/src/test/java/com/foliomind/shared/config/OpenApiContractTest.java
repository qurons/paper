package com.foliomind.shared.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * OpenAPI contract check (docs 08 §1/§3). Asserts the generated document exposes the core
 * versioned endpoints and the bearer JWT security scheme. A removal or rename of a P0 route fails
 * the build, and CI exports this document as the contract artifact.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiContractTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private static final List<String> REQUIRED_PATHS = List.of(
            "/api/v1/documents",
            "/api/v1/documents/upload-intents",
            "/api/v1/documents/{documentId}/reprocess",
            "/api/v1/documents/{documentId}/tags",
            "/api/v1/documents/{documentId}/summaries",
            "/api/v1/documents/{documentId}/extract",
            "/api/v1/documents/{documentId}/translations",
            "/api/v1/assistant/answers",
            "/api/v1/translations/{jobId}",
            "/api/v1/billing/entitlements",
            "/api/v1/billing/google-play/verify",
            "/api/v1/me/preferences",
            "/api/v1/me/consent",
            "/api/v1/me/usage",
            "/api/v1/auth/logout",
            "/api/v1/reminders",
            "/api/v1/search",
            "/api/v1/account/export"
    );

    @Test
    void openApiDocumentExposesCoreContract() throws Exception {
        MvcResult res = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode doc = json.readTree(res.getResponse().getContentAsString());
        assertThat(doc.get("openapi").asText()).isNotBlank();
        assertThat(doc.at("/info/title").asText()).isEqualTo("FolioMind API");
        assertThat(doc.at("/info/version").asText()).isEqualTo("v1");

        JsonNode paths = doc.get("paths");
        List<String> missing = new ArrayList<>();
        for (String p : REQUIRED_PATHS) {
            if (!paths.has(p)) missing.add(p);
        }
        assertThat(missing).as("missing OpenAPI paths").isEmpty();

        // Bearer JWT security scheme is declared globally.
        assertThat(doc.at("/components/securitySchemes/bearerAuth/type").asText()).isEqualTo("http");
        assertThat(doc.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
    }
}
