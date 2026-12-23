package com.foliomind.documents.application;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentChunkRepository;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.intelligence.application.AssistantService;
import com.foliomind.intelligence.api.dto.AskResponse;
import com.foliomind.privacy.application.ConsentService;
import com.foliomind.shared.error.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class DocumentProcessingTest {

    @Autowired AppUserRepository userRepository;
    @Autowired DocumentService documentService;
    @Autowired DocumentProcessingService processingService;
    @Autowired DocumentPageRepository pageRepository;
    @Autowired DocumentChunkRepository chunkRepository;
    @Autowired AssistantService assistantService;
    @Autowired ConsentService consentService;

    private UUID newOwner() {
        AppUserEntity user = new AppUserEntity();
        user.setIdentitySubject("pipeline-user-" + UUID.randomUUID());
        return userRepository.save(user).getId();
    }

    private UUID processToReady(UUID owner) {
        var intent = documentService.createUploadIntent(owner,
                new UploadIntentRequest("invoice.pdf", "application/pdf", 1024L, null));
        UUID documentId = UUID.fromString(intent.documentId());
        documentService.markUploadComplete(owner, documentId);
        processingService.processQueuedDocument(documentId);
        return documentId;
    }

    @Test
    void ocrPipelineProducesPagesChunksAndGroundedAnswer() {
        UUID owner = newOwner();
        UUID documentId = processToReady(owner);

        assertThat(pageRepository.findByDocumentIdOrderByPageNumberAsc(documentId)).isNotEmpty();
        assertThat(chunkRepository.findByDocumentIdIn(List.of(documentId))).isNotEmpty();

        // Without consent, AI must be blocked (docs 13 §3).
        assertThatThrownBy(() -> assistantService.ask(owner, List.of(documentId.toString()), "anything?"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("AI_PROCESSING");

        consentService.grant(owner, ConsentService.AI_PROCESSING, "v1", true);
        AskResponse answer = assistantService.ask(owner, List.of(documentId.toString()), "anything?");
        assertThat(answer.insufficientEvidence()).isFalse();
        assertThat(answer.evidence()).isNotEmpty();
    }
}

