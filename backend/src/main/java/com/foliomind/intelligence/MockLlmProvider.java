package com.foliomind.intelligence;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mock LLM adapter (ADR-005). Demonstrates the abstain behaviour required by the PRD:
 * when no context is provided it returns insufficientEvidence=true rather than inventing
 * an answer. Real providers plug in behind the same port.
 */
@Component
public class MockLlmProvider implements LlmProviderPort {

    @Override
    public GroundedAnswer answer(GroundedAnswerRequest request) {
        boolean hasContext = request.contextChunks() != null && !request.contextChunks().isEmpty();
        if (!hasContext) {
            return new GroundedAnswer(
                    "I could not find enough information in the selected documents.",
                    List.of(), true,
                    List.of("no_retrieved_evidence"), "mock", "mock-llm-1");
        }
        // One citation per retrieved chunk so multi-document answers show multiple sources.
        List<Evidence> evidence = new java.util.ArrayList<>();
        List<String> chunks = request.contextChunks();
        for (int i = 0; i < chunks.size(); i++) {
            evidence.add(new Evidence("n/a", i + 1, "chunk-" + i, chunks.get(i)));
        }
        return new GroundedAnswer(
                "[mock grounded answer] The documents indicate ...",
                evidence, false, List.of("mock_provider"), "mock", "mock-llm-1");
    }
}
