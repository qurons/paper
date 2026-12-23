package com.foliomind.intelligence.application;

import com.foliomind.documents.persistence.DocumentChunkEntity;
import com.foliomind.documents.persistence.DocumentChunkRepository;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.intelligence.LlmProviderPort;
import com.foliomind.intelligence.api.dto.SummaryResponse;
import com.foliomind.intelligence.domain.InteractionType;
import com.foliomind.privacy.application.ConsentService;
import com.foliomind.shared.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Grounded document summary (docs 09 §2, FR-007). Requires ownership + AI consent + quota, retrieves
 * the document's chunks as bounded context, and delegates to the LLM port. Metered per call.
 */
@Service
public class SummaryService {

    private static final int MAX_CONTEXT_CHUNKS = 8;
    private static final String PROMPT_VERSION = "summary-v1";

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final LlmProviderPort llm;
    private final ConsentService consentService;
    private final MeteringService meteringService;

    public SummaryService(DocumentRepository documentRepository,
                          DocumentChunkRepository chunkRepository,
                          LlmProviderPort llm,
                          ConsentService consentService,
                          MeteringService meteringService) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.llm = llm;
        this.consentService = consentService;
        this.meteringService = meteringService;
    }

    @Transactional
    public SummaryResponse summarize(UUID owner, UUID documentId) {
        consentService.requireActive(owner, ConsentService.AI_PROCESSING);
        meteringService.enforceAi(owner);

        documentRepository.findByIdAndOwnerUserId(documentId, owner)
                .orElseThrow(() -> ApiException.notFound("document"));

        List<DocumentChunkEntity> chunks = chunkRepository.findByDocumentIdIn(List.of(documentId));
        List<String> context = chunks.stream()
                .limit(MAX_CONTEXT_CHUNKS)
                .map(DocumentChunkEntity::getContent)
                .toList();

        LlmProviderPort.GroundedAnswer answer = llm.answer(
                new LlmProviderPort.GroundedAnswerRequest("Summarize the key points of this document.", context));

        meteringService.record(owner, InteractionType.SUMMARY, answer.modelProvider(), answer.modelName(),
                PROMPT_VERSION, String.join(" ", context).length() / 4, answer.answer().length() / 4, 1);

        return new SummaryResponse(
                UUID.randomUUID().toString(),
                documentId.toString(),
                answer.answer(),
                answer.evidence(),
                answer.insufficientEvidence());
    }
}
