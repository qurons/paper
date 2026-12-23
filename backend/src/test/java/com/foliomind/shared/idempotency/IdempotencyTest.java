package com.foliomind.shared.idempotency;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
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
class IdempotencyTest {

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  private final String owner = "idem-" + System.nanoTime();

  @Test
  void sameKeyReplaysFirstResponseAndCreatesOneDocument() throws Exception {
    String body = "{\"fileName\":\"a.pdf\",\"contentType\":\"application/pdf\",\"sizeBytes\":10}";

    MvcResult r1 =
        mvc.perform(
                post("/api/v1/documents/upload-intents")
                    .with(user(owner))
                    .header("Idempotency-Key", "k-1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andReturn();
    String id1 = json.readTree(r1.getResponse().getContentAsString()).get("documentId").asText();

    MvcResult r2 =
        mvc.perform(
                post("/api/v1/documents/upload-intents")
                    .with(user(owner))
                    .header("Idempotency-Key", "k-1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andReturn();
    String id2 = json.readTree(r2.getResponse().getContentAsString()).get("documentId").asText();

    org.junit.jupiter.api.Assertions.assertEquals(id1, id2);

    // Only one document was actually created (the replay did not reach the controller twice).
    MvcResult list =
        mvc.perform(get("/api/v1/documents").with(user(owner)))
            .andExpect(status().isOk())
            .andReturn();
    long count = json.readTree(list.getResponse().getContentAsString()).size();
    org.junit.jupiter.api.Assertions.assertEquals(1, count);
  }
}
