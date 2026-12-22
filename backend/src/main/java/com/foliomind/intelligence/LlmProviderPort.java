package com.foliomind.intelligence;

import java.util.List;

/**
 * LLM port for grounded summarisation and Q&A (docs 08 §5, 09 §5). Providers are replaceable;
 * no vendor key is ever embedded in the domain. Implementations must honour the
 * grounded-answer contract: cite provided evidence or signal insufficient evidence.
 */
public interface LlmProviderPort {

    GroundedAnswer answer(GroundedAnswerRequest request);

    record Evidence(String documentId, int page, String chunkId, String quote) {
    }

    record GroundedAnswerRequest(String question, List<String> contextChunks) {
    }

    record GroundedAnswer(String answer, List<Evidence> evidence, boolean insufficientEvidence,
                          List<String> limitations, String modelProvider, String modelName) {
    }
}
