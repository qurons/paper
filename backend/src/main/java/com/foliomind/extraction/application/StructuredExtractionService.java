package com.foliomind.extraction.application;

import com.foliomind.documents.persistence.DocumentEntity;
import com.foliomind.documents.persistence.DocumentPageEntity;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.extraction.ExtractionProviderPort;
import com.foliomind.extraction.api.dto.ExtractedEntityDto;
import com.foliomind.extraction.api.dto.ExtractResponse;
import com.foliomind.extraction.persistence.DocumentEntityRecord;
import com.foliomind.extraction.persistence.DocumentEntityRepository;
import com.foliomind.privacy.application.ConsentService;
import com.foliomind.shared.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Structured extraction (FR-009, docs 09 §2). Grounded in the document's own extracted text: every
 * fact stores its page number and evidence text plus a confidence score. Requires ownership +
 * AI-processing consent. Re-running replaces prior results (idempotent per document).
 */
@Service
public class StructuredExtractionService {

    private final DocumentRepository documentRepository;
    private final DocumentPageRepository pageRepository;
    private final DocumentEntityRepository entityRepository;
    private final ExtractionProviderPort provider;
    private final ConsentService consentService;

    public StructuredExtractionService(DocumentRepository documentRepository,
                                       DocumentPageRepository pageRepository,
                                       DocumentEntityRepository entityRepository,
                                       ExtractionProviderPort provider,
                                       ConsentService consentService) {
        this.documentRepository = documentRepository;
        this.pageRepository = pageRepository;
        this.entityRepository = entityRepository;
        this.provider = provider;
        this.consentService = consentService;
    }

    @Transactional
    public ExtractResponse extract(UUID owner, UUID documentId) {
        consentService.requireActive(owner, ConsentService.AI_PROCESSING);
        documentRepository.findByIdAndOwnerUserId(documentId, owner)
                .orElseThrow(() -> ApiException.notFound("document"));

        List<DocumentEntityRecord> stored = new ArrayList<>();
        for (DocumentPageEntity page : pageRepository.findByDocumentIdOrderByPageNumberAsc(documentId)) {
            for (ExtractionProviderPort.ExtractedCandidate c : provider.extract(page.getExtractedText(), page.getPageNumber())) {
                DocumentEntityRecord rec = new DocumentEntityRecord();
                rec.setDocumentId(documentId);
                rec.setEntityType(c.entityType().name());
                rec.setNormalizedValue(c.normalizedValue());
                rec.setRawValue(c.rawValue());
                rec.setConfidence(BigDecimal.valueOf(c.confidence()));
                rec.setPageNumber(c.pageNumber());
                rec.setEvidenceText(c.evidenceText());
                stored.add(rec);
            }
        }
        entityRepository.deleteByDocumentId(documentId);
        entityRepository.saveAll(stored);
        return new ExtractResponse(documentId.toString(), stored.stream().map(this::toDto).toList());
    }

    @Transactional(readOnly = true)
    public ExtractResponse list(UUID owner, UUID documentId) {
        documentRepository.findByIdAndOwnerUserId(documentId, owner)
                .orElseThrow(() -> ApiException.notFound("document"));
        return new ExtractResponse(documentId.toString(),
                entityRepository.findByDocumentId(documentId).stream().map(this::toDto).toList());
    }

    private ExtractedEntityDto toDto(DocumentEntityRecord r) {
        return new ExtractedEntityDto(
                r.getId().toString(),
                r.getEntityType(),
                r.getNormalizedValue(),
                r.getRawValue(),
                r.getConfidence(),
                r.getPageNumber(),
                r.getEvidenceText());
    }
}
