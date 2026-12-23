package com.foliomind.documents.api;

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
class ArchiveApiTest {

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  private final String owner = "archive-" + System.nanoTime();

  private String newDocument() throws Exception {
    String body = "{\"fileName\":\"old.pdf\",\"contentType\":\"application/pdf\",\"sizeBytes\":10}";
    MvcResult res =
        mvc.perform(
                post("/api/v1/documents/upload-intents")
                    .with(user(owner))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andReturn();
    return json.readTree(res.getResponse().getContentAsString()).get("documentId").asText();
  }

  @Test
  void archiveHidesFromDefaultListAndShowsInArchived() throws Exception {
    String docId = newDocument();

    mvc.perform(patch("/api/v1/documents/" + docId + "/archive").with(user(owner)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.archived").value(true));

    mvc.perform(get("/api/v1/documents").with(user(owner)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.id=='" + docId + "')]").doesNotExist());

    mvc.perform(get("/api/v1/documents").with(user(owner)).param("archived", "true"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.id=='" + docId + "')]").exists());

    // Unarchive restores visibility.
    mvc.perform(
            patch("/api/v1/documents/" + docId + "/archive")
                .with(user(owner))
                .param("archived", "false"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.archived").value(false));
  }
}
