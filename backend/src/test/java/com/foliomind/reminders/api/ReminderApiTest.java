package com.foliomind.reminders.api;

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
class ReminderApiTest {

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  private static final String OWNER = "reminders-user-" + System.nanoTime();

  @Test
  void createListUpdateDelete() throws Exception {
    String body =
        """
                {"title":"Renew passport","dueAt":"2027-01-01T09:00:00Z","timezone":"Asia/Tashkent","userConfirmed":true}
                """;
    MvcResult res =
        mvc.perform(
                post("/api/v1/reminders")
                    .with(user(OWNER))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("SCHEDULED"))
            .andReturn();
    String id = json.readTree(res.getResponse().getContentAsString()).get("id").asText();

    mvc.perform(get("/api/v1/reminders").with(user(OWNER)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(id));

    mvc.perform(
            patch("/api/v1/reminders/" + id)
                .with(user(OWNER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"COMPLETED\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("COMPLETED"));

    mvc.perform(delete("/api/v1/reminders/" + id).with(user(OWNER)))
        .andExpect(status().isNoContent());
  }

  @Test
  void invalidStatusRejected() throws Exception {
    String body = "{\"title\":\"x\",\"dueAt\":\"2027-01-01T09:00:00Z\",\"userConfirmed\":true}";
    MvcResult res =
        mvc.perform(
                post("/api/v1/reminders")
                    .with(user(OWNER))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andReturn();
    String id = json.readTree(res.getResponse().getContentAsString()).get("id").asText();

    mvc.perform(
            patch("/api/v1/reminders/" + id)
                .with(user(OWNER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"BOGUS\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }
}
