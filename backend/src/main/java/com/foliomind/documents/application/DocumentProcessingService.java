package com.foliomind.documents.application;

import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentChunkEntity;
import com.foliomind.documents.persistence.DocumentChunkRepository;
import com.foliomind.documents.persistence.DocumentEntity;
import com.foliomind.documents.persistence.DocumentPageEntity;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.extraction.OcrProviderPort;
import com.foliomind.processing.application.OutboxService;
import com.foliomind.shared.error.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Executes the OCR/extraction pipeline (docs 10 §2): render → OCR → page text → chunks →
 * search index. Drives the document state machine and emits outbox events. Originals are never
 * mutated. Mock OCR is used behind the port until a benchmarked engine is selected.
 */
@Service
public class DocumentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingService.class);
    private static final int DEFAULT_ASSUMED_PAGES = 1;

    private final DocumentRepository documentRepository;
    private final DocumentPageRepository pageRepository;
    private final DocumentChunkRepository chunkRepository;
    private final OcrProviderPort ocrProvider;
    private final OutboxService outboxService;

    public DocumentProcessingService(DocumentRepository documentRepository,
                                     DocumentPageRepository pageRepository,
                                     DocumentChunkRepository chunkRepository,
                                     OcrProviderPort ocrProvider,
                                     OutboxService outboxService) {
        this.documentRepository = documentRepository;
        this.pageRepository = pageRepository;
        this.chunkRepository = chunkRepository;
        this.ocrProvider = ocrProvider;
        this.outboxService = outboxService;
    }

    /**
     * Process a document that is currently QUEUED. Idempotent-ish: re-running after READY is
     * rejected by the state machine. Called by the worker and directly in tests.
     */
    @Transactional
    public DocumentStatus processQueuedDocument(UUID documentId) {
        DocumentEntity doc = documentRepository.findById(documentId)
                .orElseThrow(() -> ApiException.notFound("document"));

        if (doc.getStatus() != DocumentStatus.QUEUED) {
            throw new IllegalStateException("document " + documentId + " not in QUEUED state");
        }
        doc.transitionTo(DocumentStatus.PROCESSING);

        OcrProviderPort.OcrDocumentResult result =
                ocrProvider.recognize(doc.getObjectKey(), DEFAULT_ASSUMED_PAGES);

        List<DocumentPageEntity> pages = new ArrayList<>();
        List<DocumentChunkEntity> chunks = new ArrayList<>();
        for (OcrProviderPort.OcrPageResult p : result.pages()) {
            DocumentPageEntity page = new DocumentPageEntity();
            page.setDocumentId(documentId);
            page.setPageNumber(p.pageNumber());
            page.setExtractedText(p.text());
            page.setLanguageCode(p.languageCode());
            page.setOcrConfidence(p.confidence() == null ? null : BigDecimal.valueOf(p.confidence()));
            page.setExtractionEngine(result.engine());
            page.setExtractionVersion(result.engineVersion());
            page.setStatus(DocumentStatus.READY);
            pages.add(page);

            DocumentChunkEntity chunk = new DocumentChunkEntity();
            chunk.setDocumentId(documentId);
            chunk.setPageNumber(p.pageNumber());
            chunk.setChunkIndex(0);
            chunk.setContent(p.text());
            chunk.setTokenCount(p.text() == null ? 0 : p.text().split("\\s+").length);
            chunks.add(chunk);
        }
        pageRepository.saveAll(pages);
        chunkRepository.saveAll(chunks);

        doc.transitionTo(DocumentStatus.READY);
        documentRepository.save(doc);

        outboxService.append("document", documentId, "DocumentReady",
                "{\"status\":\"READY\",\"pages\":" + pages.size() + "}");

        log.info("document processed documentId={} pages={}", documentId, pages.size());
        return doc.getStatus();
    }
}
