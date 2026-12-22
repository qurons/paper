package com.foliomind.documents.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentsApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private static final String OWNER = "alice";

    private String createUploadIntentAs(String user) throws Exception {
        String body = """
                {"fileName":"warranty.pdf","contentType":"application/pdf","sizeBytes":1839200,
                 "sha256":"0000000000000000000000000000000000000000000000000000000000000000"}
                """;
        MvcResult res = mvc.perform(post("/api/v1/documents/upload-intents")
                        .with(user(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentId").exists())
                .andExpect(jsonPath("$.uploadUrl").exists())
                .andReturn();
        JsonNode node = json.readTree(res.getResponse().getContentAsString());
        return node.get("documentId").asText();
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mvc.perform(get("/api/v1/documents"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fullDocumentLifecycle() throws Exception {
        String documentId = createUploadIntentAs(OWNER);

        mvc.perform(post("/api/v1/documents/" + documentId + "/upload-complete").with(user(OWNER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("QUEUED"));

        mvc.perform(get("/api/v1/documents").with(user(OWNER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(documentId));

        mvc.perform(patch("/api/v1/documents/" + documentId).with(user(OWNER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Car Warranty\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Car Warranty"));

        mvc.perform(delete("/api/v1/documents/" + documentId).with(user(OWNER)))
                .andExpect(status().isAccepted());
    }

    @Test
    void documentsAreIsolatedBetweenOwners() throws Exception {
        String documentId = createUploadIntentAs(OWNER);

        // A different user must not see or access someone else's document.
        mvc.perform(get("/api/v1/documents/" + documentId).with(user("bob")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.correlationId").exists());
    }

    @Test
    void unsupportedFileTypeIsRejected() throws Exception {
        String body = """
                {"fileName":"malware.exe","contentType":"application/x-msdownload","sizeBytes":1024}
                """;
        mvc.perform(post("/api/v1/documents/upload-intents")
                        .with(user(OWNER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE"));
    }

    @Test
    void validationErrorReturnsStableEnvelope() throws Exception {
        String body = """
                {"fileName":"","contentType":"application/pdf","sizeBytes":1}
                """;
        MvcResult res = mvc.perform(post("/api/v1/documents/upload-intents")
                        .with(user(OWNER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andReturn();
        assertThat(res.getResponse().getContentAsString()).contains("fileName");
    }
}
