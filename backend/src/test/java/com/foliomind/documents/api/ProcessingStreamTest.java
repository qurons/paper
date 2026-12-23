package com.foliomind.documents.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import java.util.UUID;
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
class ProcessingStreamTest {

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired AppUserRepository userRepository;
  @Autowired DocumentService documentService;
  @Autowired DocumentProcessingService processingService;

  private String readyDocument() throws Exception {
    String subject = "stream-" + UUID.randomUUID();
    AppUserEntity u = new AppUserEntity();
    u.setIdentitySubject(subject);
    UUID owner = userRepository.save(u).getId();

    var intent =
        documentService.createUploadIntent(
            owner, new UploadIntentRequest("a.pdf", "application/pdf", 1024L, null));
    UUID docId = UUID.fromString(intent.documentId());
    documentService.markUploadComplete(owner, docId);
    processingService.processQueuedDocument(docId); // → READY
    return subject + "|" + docId;
  }

  @Test
  void snapshotReturnsReadyStatus() throws Exception {
    String[] parts = readyDocument().split("\\|");
    mvc.perform(get("/api/v1/documents/" + parts[1] + "/processing").with(user(parts[0])))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("READY"))
        .andExpect(jsonPath("$.terminal").value(true))
        .andExpect(jsonPath("$.progress").value(100))
        .andExpect(jsonPath("$.pages.length()").value(1));
  }

  @Test
  void streamEmitsStatusEventAndCompletes() throws Exception {
    String[] parts = readyDocument().split("\\|");
    MvcResult r =
        mvc.perform(
                get("/api/v1/documents/" + parts[1] + "/processing/stream")
                    .with(user(parts[0]))
                    .accept(MediaType.TEXT_EVENT_STREAM))
            .andExpect(request().asyncStarted())
            .andReturn();

    MvcResult dispatched = mvc.perform(asyncDispatch(r)).andExpect(status().isOk()).andReturn();
    String body = dispatched.getResponse().getContentAsString();
    assertThat(body).contains("event:status");
    assertThat(body).contains("READY");
  }
}
