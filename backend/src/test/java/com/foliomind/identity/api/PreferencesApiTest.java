package com.foliomind.identity.api;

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
class PreferencesApiTest {

    @Autowired MockMvc mvc;

    private final String owner = "pref-" + System.nanoTime();

    @Test
    void patchPersistsLocaleAndTimezoneAndReflectedInMe() throws Exception {
        mvc.perform(patch("/api/v1/me/preferences").with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locale\":\"uz\",\"timezone\":\"Asia/Tashkent\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locale").value("uz"))
                .andExpect(jsonPath("$.timezone").value("Asia/Tashkent"));

        mvc.perform(get("/api/v1/me").with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locale").value("uz"))
                .andExpect(jsonPath("$.timezone").value("Asia/Tashkent"));
    }

    @Test
    void invalidTimezoneRejected() throws Exception {
        mvc.perform(patch("/api/v1/me/preferences").with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locale\":\"en\",\"timezone\":\"Not/AZone\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void invalidLocaleRejected() throws Exception {
        mvc.perform(patch("/api/v1/me/preferences").with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locale\":\"12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
