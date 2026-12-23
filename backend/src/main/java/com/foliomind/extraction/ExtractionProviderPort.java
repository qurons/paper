package com.foliomind.extraction;

import java.util.List;

/**
 * Structured extraction port (docs 09 §2, FR-009). Adapters may be heuristic or LLM-based;
 * every candidate carries a confidence score and the page + evidence text it came from so results
 * stay grounded and reviewable. Document text is untrusted input.
 */
public interface ExtractionProviderPort {

    List<ExtractedCandidate> extract(String pageText, int pageNumber);

    record ExtractedCandidate(
            EntityType entityType,
            String normalizedValue,
            String rawValue,
            double confidence,
            int pageNumber,
            String evidenceText
    ) {
    }
}
