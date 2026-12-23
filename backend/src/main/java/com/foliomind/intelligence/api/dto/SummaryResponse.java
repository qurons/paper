package com.foliomind.intelligence.api.dto;

import com.foliomind.intelligence.LlmProviderPort;

import java.util.List;

/** Grounded summary response (FR-007). */
public record SummaryResponse(
        String summaryId,
        String documentId,
        String summary,
        List<LlmProviderPort.Evidence> evidence,
        boolean insufficientEvidence
) {
}
