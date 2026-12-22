package com.foliomind.intelligence.api.dto;

import com.foliomind.intelligence.LlmProviderPort;

import java.util.List;

/** Grounded answer response (API spec §4). */
public record AskResponse(
        String answerId,
        String answer,
        List<LlmProviderPort.Evidence> evidence,
        boolean insufficientEvidence,
        List<String> limitations
) {
}
