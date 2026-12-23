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
class TagsApiTest {

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  private final String owner = "tags-" + System.nanoTime();

  private String newDocument() throws Exception {
    String body = "{\"fileName\":\"tax.pdf\",\"contentType\":\"application/pdf\",\"sizeBytes\":10}";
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
  void tagAddListFilterRemove() throws Exception {
    String docId = newDocument();

    mvc.perform(
            post("/api/v1/documents/" + docId + "/tags")
                .with(user(owner))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"finance\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$[?(@.name=='finance')]").exists());

    // Duplicate add is idempotent (still one finance tag).
    mvc.perform(
            post("/api/v1/documents/" + docId + "/tags")
                .with(user(owner))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Finance\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.length()").value(1));

    mvc.perform(get("/api/v1/documents").with(user(owner)).param("tag", "finance"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.id=='" + docId + "')]").exists());

    mvc.perform(get("/api/v1/documents/" + docId).with(user(owner)))
        .andExpect(jsonPath("$.tags[0]").value("finance"));
  }

  @Test
  void categoryFilterAndValidation() throws Exception {
    String docId = newDocument();
    mvc.perform(
            patch("/api/v1/documents/" + docId)
                .with(user(owner))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Tax 2026\",\"category\":\"RECEIPT\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.category").value("RECEIPT"));

    mvc.perform(get("/api/v1/documents").with(user(owner)).param("category", "receipt"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.id=='" + docId + "')]").exists());

    mvc.perform(
            patch("/api/v1/documents/" + docId)
                .with(user(owner))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"x\",\"category\":\"NOT_A_CATEGORY\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void blankTagNameRejected() throws Exception {
    String docId = newDocument();
    mvc.perform(
            post("/api/v1/documents/" + docId + "/tags")
                .with(user(owner))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"   \"}"))
        .andExpect(status().isBadRequest());
  }
}
