package com.foliomind.billing.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BillingApiTest {

    @Autowired MockMvc mvc;

    private final String owner = "billing-user-" + System.nanoTime();

    @Test
    void newUsersAreFreeAndAdSupported() throws Exception {
        mvc.perform(get("/api/v1/billing/entitlements").with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tier").value("FREE"))
                .andExpect(jsonPath("$.adFree").value(false));
    }

    @Test
    void validPurchaseGrantsProAdFree() throws Exception {
        mvc.perform(post("/api/v1/billing/google-play/verify").with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"pro_monthly\",\"purchaseToken\":\"valid-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tier").value("PRO"))
                .andExpect(jsonPath("$.adFree").value(true));

        mvc.perform(get("/api/v1/billing/entitlements").with(user(owner)))
                .andExpect(jsonPath("$.tier").value("PRO"))
                .andExpect(jsonPath("$.adFree").value(true));
    }

    @Test
    void invalidPurchaseRejected() throws Exception {
        mvc.perform(post("/api/v1/billing/google-play/verify").with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"pro_monthly\",\"purchaseToken\":\"bogus\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }
}
