package com.foliomind.intelligence.application;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.privacy.application.ConsentService;
import com.foliomind.shared.error.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {"foliomind.quotas.free.ai-per-day=2"})
@ActiveProfiles("test")
class MeteringQuotaTest {

    @Autowired AppUserRepository userRepository;
    @Autowired DocumentService documentService;
    @Autowired DocumentProcessingService processingService;
    @Autowired ConsentService consentService;
    @Autowired AssistantService assistantService;
    @Autowired MeteringService meteringService;

    private UUID readyDoc(UUID owner) {
        var intent = documentService.createUploadIntent(owner,
                new UploadIntentRequest("x.pdf", "application/pdf", 1024L, null));
        UUID id = UUID.fromString(intent.documentId());
        documentService.markUploadComplete(owner, id);
        processingService.processQueuedDocument(id);
        return id;
    }

    @Test
    void aiCallsAreCountedAndCappedPerDay() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("quota-" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();
        consentService.grant(owner, ConsentService.AI_PROCESSING, "v1", true);
        UUID docId = readyDoc(owner);

        assistantService.ask(owner, List.of(docId.toString()), "q1");
        assistantService.ask(owner, List.of(docId.toString()), "q2");

        Map<String, Object> usage = meteringService.usageSnapshot(owner);
        assertThat(usage.get("tier")).isEqualTo("FREE");
        assertThat(usage.get("aiUsedToday")).isEqualTo(2L);
        assertThat(usage.get("aiLimitPerDay")).isEqualTo(2);

        assertThatThrownBy(() -> assistantService.ask(owner, List.of(docId.toString()), "q3"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Daily AI limit");
    }
}
