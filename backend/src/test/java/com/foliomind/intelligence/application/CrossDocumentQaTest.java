package com.foliomind.intelligence.application;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.intelligence.api.dto.AskResponse;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.privacy.application.ConsentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CrossDocumentQaTest {

    @Autowired AppUserRepository userRepository;
    @Autowired DocumentService documentService;
    @Autowired DocumentProcessingService processingService;
    @Autowired ConsentService consentService;
    @Autowired AssistantService assistantService;

    private UUID readyDoc(UUID owner) {
        var intent = documentService.createUploadIntent(owner,
                new UploadIntentRequest("d.pdf", "application/pdf", 1024L, null));
        UUID id = UUID.fromString(intent.documentId());
        documentService.markUploadComplete(owner, id);
        processingService.processQueuedDocument(id);
        return id;
    }

    @Test
    void answersAcrossMultipleDocumentsWithCitations() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("xdoc-" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();
        consentService.grant(owner, ConsentService.AI_PROCESSING, "v1", true);

        UUID docA = readyDoc(owner);
        UUID docB = readyDoc(owner);

        AskResponse answer = assistantService.ask(owner,
                List.of(docA.toString(), docB.toString()), "compare the two documents");

        assertThat(answer.insufficientEvidence()).isFalse();
        // Balanced retrieval draws context from both documents -> multiple citations.
        assertThat(answer.evidence().size()).isGreaterThanOrEqualTo(2);
    }
}
