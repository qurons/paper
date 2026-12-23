package com.foliomind.ingestion.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SignedUrlExpiryTest {

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  private final String owner = "signed-url-" + System.nanoTime();

  @Test
  void uploadIntentUrlIsShortLived() throws Exception {
    String body = "{\"fileName\":\"a.pdf\",\"contentType\":\"application/pdf\",\"sizeBytes\":10}";
    MvcResult res =
        mvc.perform(
                post("/api/v1/documents/upload-intents")
                    .with(user(owner))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.uploadUrl").exists())
            .andExpect(jsonPath("$.expiresAt").exists())
            .andReturn();

    Instant expiresAt =
        Instant.parse(
            json.readTree(res.getResponse().getContentAsString()).get("expiresAt").asText());
    Duration ttl = Duration.between(Instant.now(), expiresAt);
    // Upload TTL is 15 minutes; assert it is in the future and bounded (not perpetual).
    assertThat(ttl).isGreaterThan(Duration.ofMinutes(13));
    assertThat(ttl).isLessThan(Duration.ofMinutes(16));
  }

  @Test
  void downloadUrlIsShorterLivedThanUpload() throws Exception {
    String body = "{\"fileName\":\"a.pdf\",\"contentType\":\"application/pdf\",\"sizeBytes\":10}";
    MvcResult res =
        mvc.perform(
                post("/api/v1/documents/upload-intents")
                    .with(user(owner))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andReturn();
    String docId = json.readTree(res.getResponse().getContentAsString()).get("documentId").asText();

    MvcResult dl =
        mvc.perform(get("/api/v1/documents/" + docId + "/download-url").with(user(owner)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.downloadUrl").exists())
            .andExpect(jsonPath("$.expiresAt").exists())
            .andReturn();

    Instant expiresAt =
        Instant.parse(
            json.readTree(dl.getResponse().getContentAsString()).get("expiresAt").asText());
    Duration ttl = Duration.between(Instant.now(), expiresAt);
    // Download TTL is 5 minutes.
    assertThat(ttl).isGreaterThan(Duration.ofMinutes(4));
    assertThat(ttl).isLessThan(Duration.ofMinutes(6));
  }
}
