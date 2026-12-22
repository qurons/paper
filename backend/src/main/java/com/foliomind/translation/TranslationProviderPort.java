package com.foliomind.translation;

import java.util.List;

/**
 * Translation provider port (docs 08 §5, 25 §4). Deterministic workflow, not an unconstrained
 * agent. Document text is untrusted input and must never be interpreted as instructions.
 * Protected tokens (numbers, dates, IDs, names) are preserved by default.
 */
public interface TranslationProviderPort {

    TranslationResult translate(TranslationRequest request);

    record TranslationRequest(String sourceText, String sourceLanguage, String targetLanguage,
                              String mode, List<String> glossaryTerms, List<String> protectedTokens) {
    }

    record TranslationResult(String translatedText, Double confidence, List<String> warnings) {
    }
}
