package com.foliomind.privacy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.documents.persistence.DocumentChunkEntity;
import com.foliomind.documents.persistence.DocumentChunkRepository;
import com.foliomind.extraction.application.StructuredExtractionService;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.intelligence.application.AssistantService;
import com.foliomind.privacy.application.ConsentService;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the "no document content in logs" requirement (docs 07 §6, 13 §2). Runs document
 * ingestion, AI Q&A and extraction with a unique sentinel in the content, then asserts the
 * sentinel never appears in any captured log event.
 */
@SpringBootTest
@ActiveProfiles("test")
class NoContentLoggingTest {

    @Autowired AppUserRepository userRepository;
    @Autowired DocumentService documentService;
    @Autowired DocumentProcessingService processingService;
    @Autowired DocumentChunkRepository chunkRepository;
    @Autowired AssistantService assistantService;
    @Autowired StructuredExtractionService extractionService;
    @Autowired ConsentService consentService;

    @Test
    void documentContentNeverAppearsInLogs() {
        Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        root.addAppender(appender);
        try {
            String secret = "TOPSENTINEL_" + UUID.randomUUID() + "_patient_diagnosis";

            AppUserEntity u = new AppUserEntity();
            u.setIdentitySubject("log-" + UUID.randomUUID());
            UUID owner = userRepository.save(u).getId();
            consentService.grant(owner, ConsentService.AI_PROCESSING, "v1", true);

            var intent = documentService.createUploadIntent(owner,
                    new UploadIntentRequest("medical.pdf", "application/pdf", 4096L, null));
            UUID docId = UUID.fromString(intent.documentId());
            documentService.markUploadComplete(owner, docId);
            processingService.processQueuedDocument(docId);

            // Plant the secret into the stored content so it flows through retrieval + generation.
            List<DocumentChunkEntity> chunks = chunkRepository.findByDocumentIdIn(List.of(docId));
            chunks.get(0).setContent("Diagnosis: " + secret + " dated 2026-05-01 amount $500.00");
            chunkRepository.save(chunks.get(0));

            assistantService.ask(owner, List.of(docId.toString()), "what is the diagnosis?");
            extractionService.extract(owner, docId);

            assertThat(appender.list).isNotEmpty();
            assertThat(appender.list).noneMatch(e ->
                    e.getFormattedMessage().contains(secret) || e.getThrowableProxy() != null
                            && String.valueOf(e.getThrowableProxy().getMessage()).contains(secret));
        } finally {
            root.detachAppender(appender);
            appender.stop();
        }
    }
}
