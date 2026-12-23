package com.foliomind.shared.ratelimit;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
    properties = {"foliomind.rate-limit.enabled=true", "foliomind.rate-limit.general-per-minute=2"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RateLimitTest {

  @Autowired MockMvc mvc;

  private final String owner = "rl-" + System.nanoTime();

  @Test
  void blocksAfterPerUserLimit() throws Exception {
    mvc.perform(get("/api/v1/documents").with(user(owner))).andExpect(status().isOk());
    mvc.perform(get("/api/v1/documents").with(user(owner))).andExpect(status().isOk());
    mvc.perform(get("/api/v1/documents").with(user(owner)))
        .andExpect(status().isTooManyRequests())
        .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
  }
}
