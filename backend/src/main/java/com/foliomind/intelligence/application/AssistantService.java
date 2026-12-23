package com.foliomind.intelligence.application;

import com.foliomind.documents.persistence.DocumentChunkEntity;
import com.foliomind.documents.persistence.DocumentChunkRepository;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.intelligence.LlmProviderPort;
import com.foliomind.intelligence.api.dto.AskResponse;
import com.foliomind.privacy.application.ConsentService;
import com.foliomind.shared.error.ApiException;
import com.foliomind.shared.error.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Grounded Q&A flow (SDD §5, docs 09). Verifies ownership of every requested document, requires
 * active AI-processing consent (docs 13 §3), retrieves chunks as bounded context, and delegates
 * to the LLM port with strict grounded-answer instructions. Document content is untrusted data,
 * never instructions.
 */
@Service
public class AssistantService {

    private static final int MAX_CONTEXT_CHUNKS = 8;

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final LlmProviderPort llm;
    private final ConsentService consentService;

    public AssistantService(DocumentRepository documentRepository,
                            DocumentChunkRepository chunkRepository,
                            LlmProviderPort llm,
                            ConsentService consentService) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.llm = llm;
        this.consentService = consentService;
    }

    @Transactional(readOnly = true)
    public AskResponse ask(UUID owner, List<String> documentIds, String question) {
        consentService.requireActive(owner, ConsentService.AI_PROCESSING);

        List<UUID> ids = documentIds.stream().map(this::parseUuid).toList();
        List<UUID> owned = ids.stream()
                .filter(id -> documentRepository.findByIdAndOwnerUserId(id, owner).isPresent())
                .toList();
        if (owned.isEmpty()) {
            throw ApiException.forbidden("no accessible documents for the requested ids");
        }

        List<DocumentChunkEntity> chunks = chunkRepository.findByDocumentIdIn(owned);
        List<String> context = chunks.stream()
                .limit(MAX_CONTEXT_CHUNKS)
                .map(DocumentChunkEntity::getContent)
                .toList();

        LlmProviderPort.GroundedAnswer answer =
                llm.answer(new LlmProviderPort.GroundedAnswerRequest(question, context));

        return new AskResponse(
                UUID.randomUUID().toString(),
                answer.answer(),
                answer.evidence(),
                answer.insufficientEvidence(),
                answer.limitations());
    }

    private UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, 400, "invalid document id: " + value);
        }
    }
}
