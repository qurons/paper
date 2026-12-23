package com.foliomind.privacy.api;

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
class PrivacyApiTest {

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  @Test
  void exportReturnsOwnDocumentsThenDeletionQueues() throws Exception {
    String owner = "privacy-user-" + System.nanoTime();

    String body = "{\"fileName\":\"x.pdf\",\"contentType\":\"application/pdf\",\"sizeBytes\":10}";
    MvcResult res =
        mvc.perform(
                post("/api/v1/documents/upload-intents")
                    .with(user(owner))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andReturn();
    json.readTree(res.getResponse().getContentAsString()).get("documentId").asText();

    mvc.perform(post("/api/v1/account/export").with(user(owner)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.documents").isArray());

    mvc.perform(delete("/api/v1/account").with(user(owner)))
        .andExpect(status().isAccepted())
        .andExpect(jsonPath("$.status").value("DELETION_PENDING"));
  }
}
