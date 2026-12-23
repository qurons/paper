package com.foliomind.documents.application;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.shared.error.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ReprocessTest {

    @Autowired AppUserRepository userRepository;
    @Autowired DocumentService documentService;
    @Autowired DocumentProcessingService processingService;
    @Autowired DocumentPageRepository pageRepository;

    private UUID readyDoc(UUID owner) {
        var intent = documentService.createUploadIntent(owner,
                new UploadIntentRequest("a.pdf", "application/pdf", 1024L, null));
        UUID id = UUID.fromString(intent.documentId());
        documentService.markUploadComplete(owner, id);
        processingService.processQueuedDocument(id);
        return id;
    }

    @Test
    void reprocessClearsPriorOutputAndRequeues() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("reproc-" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();
        UUID docId = readyDoc(owner);
        assertThat(pageRepository.findByDocumentIdOrderByPageNumberAsc(docId)).isNotEmpty();

        DocumentStatus status = processingService.reprocess(owner, docId);
        assertThat(status).isEqualTo(DocumentStatus.QUEUED);
        // Prior pages cleared so the worker can regenerate without conflicts.
        assertThat(pageRepository.findByDocumentIdOrderByPageNumberAsc(docId)).isEmpty();

        // Worker re-runs and produces READY again with pages.
        assertThat(processingService.processQueuedDocument(docId)).isEqualTo(DocumentStatus.READY);
        assertThat(pageRepository.findByDocumentIdOrderByPageNumberAsc(docId)).isNotEmpty();
    }

    @Test
    void cannotReprocessFromNonProcessedState() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("reproc2-" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();
        var intent = documentService.createUploadIntent(owner,
                new UploadIntentRequest("b.pdf", "application/pdf", 1024L, null));
        UUID docId = UUID.fromString(intent.documentId());
        documentService.markUploadComplete(owner, docId); // QUEUED, not yet processed

        assertThatThrownBy(() -> processingService.reprocess(owner, docId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cannot be reprocessed");
    }
}
