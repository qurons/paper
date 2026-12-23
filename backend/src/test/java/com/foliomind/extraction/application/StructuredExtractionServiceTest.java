package com.foliomind.extraction.application;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.documents.persistence.DocumentPageEntity;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.extraction.api.dto.ExtractResponse;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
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
class StructuredExtractionServiceTest {

    @Autowired AppUserRepository userRepository;
    @Autowired DocumentService documentService;
    @Autowired DocumentProcessingService processingService;
    @Autowired DocumentPageRepository pageRepository;
    @Autowired ConsentService consentService;
    @Autowired StructuredExtractionService extractionService;

    private UUID readyDocumentWithText(UUID owner, String text) {
        var intent = documentService.createUploadIntent(owner,
                new UploadIntentRequest("doc.pdf", "application/pdf", 2048L, null));
        UUID docId = UUID.fromString(intent.documentId());
        documentService.markUploadComplete(owner, docId);
        processingService.processQueuedDocument(docId);
        List<DocumentPageEntity> pages = pageRepository.findByDocumentIdOrderByPageNumberAsc(docId);
        pages.get(0).setExtractedText(text);
        pageRepository.save(pages.get(0));
        return docId;
    }

    @Test
    void extractPersistsGroundedFactsAndListsThem() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("ex-" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();

        UUID docId = readyDocumentWithText(owner,
                "Invoice INV-2045 between Acme Corp and Jane Doe. Total $1,200.00. Valid 2026-05-01.");

        // Consent required.
        assertThatThrownBy(() -> extractionService.extract(owner, docId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("AI_PROCESSING");

        consentService.grant(owner, ConsentService.AI_PROCESSING, "v1", true);

        ExtractResponse res = extractionService.extract(owner, docId);
        assertThat(res.documentId()).isEqualTo(docId.toString());
        assertThat(res.entities()).anyMatch(e -> e.entityType().equals("DATE") && e.normalizedValue().equals("2026-05-01"));
        assertThat(res.entities()).anyMatch(e -> e.entityType().equals("AMOUNT"));
        assertThat(res.entities()).allMatch(e -> e.pageNumber() != null && e.confidence() != null);

        // Re-run is idempotent (no duplication) and list returns stored rows.
        ExtractResponse again = extractionService.extract(owner, docId);
        assertThat(again.entities().size()).isEqualTo(res.entities().size());
        assertThat(extractionService.list(owner, docId).entities().size()).isEqualTo(res.entities().size());
    }

    @Test
    void cannotExtractAnotherUsersDocument() {
        AppUserEntity alice = new AppUserEntity();
        alice.setIdentitySubject("ex-alice-" + UUID.randomUUID());
        UUID aliceId = userRepository.save(alice).getId();
        consentService.grant(aliceId, ConsentService.AI_PROCESSING, "v1", true);
        UUID docId = readyDocumentWithText(aliceId, "Contract 2026-01-01");

        AppUserEntity bob = new AppUserEntity();
        bob.setIdentitySubject("ex-bob-" + UUID.randomUUID());
        UUID bobId = userRepository.save(bob).getId();
        consentService.grant(bobId, ConsentService.AI_PROCESSING, "v1", true);

        assertThatThrownBy(() -> extractionService.extract(bobId, docId))
                .isInstanceOf(ApiException.class);
    }
}
