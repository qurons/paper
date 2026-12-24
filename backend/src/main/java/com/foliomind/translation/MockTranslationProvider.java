package com.foliomind.translation;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Mock translation adapter (ADR-005). Echoes a labelled placeholder and surfaces a warning so
 * callers know output is assistive, not certified. Active when {@code foliomind.ai.provider=mock}
 * or unset.
 */
@Component
@ConditionalOnProperty(name = "foliomind.ai.provider", havingValue = "mock", matchIfMissing = true)
public class MockTranslationProvider implements TranslationProviderPort {

  @Override
  public TranslationResult translate(TranslationRequest request) {
    List<String> warnings = new ArrayList<>();
    warnings.add("mock_provider_output");
    warnings.add("not_certified_translation");
    String text = "[mock:" + request.targetLanguage() + "] " + request.sourceText();
    return new TranslationResult(text, 0.0, warnings);
  }
}
