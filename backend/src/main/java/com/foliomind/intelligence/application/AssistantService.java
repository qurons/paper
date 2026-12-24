package com.foliomind.intelligence.application;

import com.foliomind.documents.persistence.DocumentChunkEntity;
import com.foliomind.documents.persistence.DocumentChunkRepository;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.intelligence.LlmProviderPort;
import com.foliomind.intelligence.api.dto.AskResponse;
import com.foliomind.intelligence.domain.InteractionType;
import com.foliomind.privacy.application.ConsentService;
import com.foliomind.shared.error.ApiException;
import com.foliomind.shared.error.ErrorCode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Grounded Q&A flow (SDD §5, docs 09), including cross-document questions. Verifies ownership of
 * every requested document, requires active AI consent and quota, retrieves a balanced set of
 * chunks across the selected documents as bounded context, and delegates to the LLM port. Document
 * content is untrusted data, never instructions. Each call is metered.
 */
@Service
public class AssistantService {

  private static final int MAX_CONTEXT_CHUNKS = 8;
  private static final String PROMPT_VERSION = "qa-v1";

  private final DocumentRepository documentRepository;
  private final DocumentChunkRepository chunkRepository;
  private final LlmProviderPort llm;
  private final ConsentService consentService;
  private final MeteringService meteringService;

  public AssistantService(
      DocumentRepository documentRepository,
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
  public AskResponse ask(UUID owner, List<String> documentIds, String question) {
    consentService.requireActive(owner, ConsentService.AI_PROCESSING);
    meteringService.enforceAi(owner);

    List<UUID> ids = documentIds.stream().map(this::parseUuid).toList();
    List<UUID> owned =
        ids.stream()
            .filter(id -> documentRepository.findByIdAndOwnerUserId(id, owner).isPresent())
            .toList();
    if (owned.isEmpty()) {
      throw ApiException.forbidden("no accessible documents for the requested ids");
    }

    List<DocumentChunkEntity> context = balancedContext(owned, MAX_CONTEXT_CHUNKS);
    List<String> texts = context.stream().map(DocumentChunkEntity::getContent).toList();

    LlmProviderPort.GroundedAnswer answer =
        llm.answer(new LlmProviderPort.GroundedAnswerRequest(question, texts));

    meteringService.record(
        owner,
        InteractionType.QA,
        answer.modelProvider(),
        answer.modelName(),
        PROMPT_VERSION,
        estimateTokens(String.join(" ", texts)),
        estimateTokens(answer.answer()),
        1);

    // Ground citations from the retrieved chunks when the provider returns none (e.g. Gemini).
    List<LlmProviderPort.Evidence> evidence = answer.evidence();
    if (evidence == null || evidence.isEmpty()) {
      evidence =
          context.stream()
              .map(
                  c ->
                      new LlmProviderPort.Evidence(
                          c.getDocumentId().toString(),
                          c.getPageNumber(),
                          c.getId().toString(),
                          excerpt(c.getContent())))
              .toList();
    }

    return new AskResponse(
        UUID.randomUUID().toString(),
        answer.answer(),
        evidence,
        answer.insufficientEvidence(),
        answer.limitations());
  }

  private static String excerpt(String content) {
    if (content == null) return "";
    return content.length() <= 200 ? content : content.substring(0, 200);
  }

  /**
   * Interleave chunks across the selected documents (round-robin) so no single document dominates
   * the context window — the basis for cross-document answers (docs 09 §2).
   */
  private List<DocumentChunkEntity> balancedContext(List<UUID> documentIds, int max) {
    List<Deque<DocumentChunkEntity>> perDoc = new ArrayList<>();
    for (UUID id : documentIds) {
      List<DocumentChunkEntity> cs = chunkRepository.findByDocumentIdIn(List.of(id));
      if (!cs.isEmpty()) {
        perDoc.add(new ArrayDeque<>(cs));
      }
    }
    List<DocumentChunkEntity> out = new ArrayList<>();
    boolean progressed = true;
    while (out.size() < max && progressed) {
      progressed = false;
      for (Deque<DocumentChunkEntity> q : perDoc) {
        if (!q.isEmpty()) {
          out.add(q.poll());
          progressed = true;
          if (out.size() >= max) break;
        }
      }
    }
    return out;
  }

  private int estimateTokens(String text) {
    return text == null ? 0 : Math.max(0, text.length() / 4);
  }

  private UUID parseUuid(String value) {
    try {
      return UUID.fromString(value);
    } catch (IllegalArgumentException e) {
      throw new ApiException(ErrorCode.VALIDATION_ERROR, 400, "invalid document id: " + value);
    }
  }
}
