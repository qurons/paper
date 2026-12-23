package com.foliomind.translation.application;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.privacy.application.ConsentService;
import com.foliomind.shared.error.ApiException;
import com.foliomind.translation.api.dto.CreateTranslationRequest;
import com.foliomind.translation.api.dto.TranslationJobDto;
import com.foliomind.translation.api.dto.TranslationPageDto;
import com.foliomind.translation.domain.TranslationStatus;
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
class TranslationServiceTest {

    @Autowired AppUserRepository userRepository;
    @Autowired DocumentService documentService;
    @Autowired DocumentProcessingService processingService;
    @Autowired ConsentService consentService;
    @Autowired TranslationService translationService;

    private UUID readyDocument(UUID owner) {
        var intent = documentService.createUploadIntent(owner,
                new UploadIntentRequest("contract.pdf", "application/pdf", 4096L, null));
        UUID docId = UUID.fromString(intent.documentId());
        documentService.markUploadComplete(owner, docId);
        processingService.processQueuedDocument(docId);
        return docId;
    }

    @Test
    void translationRequiresConsent() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("tr-noc" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();
        UUID docId = readyDocument(owner);

        assertThatThrownBy(() -> translationService.createJob(owner, docId,
                new CreateTranslationRequest("ru", "LAYOUT_PRESERVING", "en", null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("TRANSLATION");
    }

    @Test
    void fullTranslationLifecycleWithReviewAndCorrection() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("tr-full" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();
        consentService.grant(owner, ConsentService.TRANSLATION, "v1", true);
        UUID docId = readyDocument(owner);

        TranslationJobDto job = translationService.createJob(owner, docId,
                new CreateTranslationRequest("ru", "LAYOUT_PRESERVING", "en", null));

        // Mock provider returns low confidence -> review required + warnings.
        assertThat(job.status()).isIn(TranslationStatus.REVIEW_REQUIRED.name(), TranslationStatus.COMPLETED.name());
        assertThat(job.warnings()).isNotEmpty();

        List<TranslationPageDto> pages = translationService.pages(owner, UUID.fromString(job.jobId()));
        assertThat(pages).isNotEmpty();
        String segmentId = pages.get(0).segments().get(0).segmentId();

        translationService.correctSegment(owner, UUID.fromString(job.jobId()), UUID.fromString(segmentId),
                "Исправленный перевод");

        TranslationJobDto finalized = translationService.finalizeJob(owner, UUID.fromString(job.jobId()));
        assertThat(finalized.status()).isEqualTo(TranslationStatus.COMPLETED.name());

        var url = translationService.download(owner, UUID.fromString(job.jobId()));
        assertThat(url.url()).isNotBlank();
    }
}
