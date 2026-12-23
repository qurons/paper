package com.foliomind.intelligence.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ConsentAndSummaryApiTest {

    @Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @Autowired ObjectMapper json;

    private String createReadyDocument(String owner) throws Exception {
        String body = "{\"fileName\":\"a.pdf\",\"contentType\":\"application/pdf\",\"sizeBytes\":2048}";
        MvcResult res = mvc.perform(post("/api/v1/documents/upload-intents").with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        String id = json.readTree(res.getResponse().getContentAsString()).get("documentId").asText();
        mvc.perform(post("/api/v1/documents/" + id + "/upload-complete").with(user(owner)))
                .andExpect(status().isOk());
        return id;
    }

    @Test
    void summaryRequiresConsentThenSucceeds() throws Exception {
        String owner = "consent-user-" + System.nanoTime();
        String documentId = createReadyDocument(owner);

        // No consent yet -> 403 CONSENT_REQUIRED.
        mvc.perform(post("/api/v1/documents/" + documentId + "/summaries").with(user(owner)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CONSENT_REQUIRED"));

        // Grant consent.
        mvc.perform(post("/api/v1/me/consent").with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"AI_PROCESSING\",\"policyVersion\":\"v1\",\"granted\":true}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/me/consent").with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.AI_PROCESSING").value(true));

        // Now summary is allowed.
        mvc.perform(post("/api/v1/documents/" + documentId + "/summaries").with(user(owner)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentId").value(documentId));
    }

    @Test
    void unsupportedConsentTypeRejected() throws Exception {
        mvc.perform(post("/api/v1/me/consent").with(user("u-" + System.nanoTime()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"UNKNOWN\",\"policyVersion\":\"v1\",\"granted\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
