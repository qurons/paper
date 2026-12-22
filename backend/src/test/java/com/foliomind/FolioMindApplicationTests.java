package com.foliomind;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class FolioMindApplicationTests {

    @Test
    void contextLoads() {
        // Proves the full wiring boots: JPA entities, security resource-server config,
        // controllers, disabled storage adapter and mock provider adapters.
    }
}
