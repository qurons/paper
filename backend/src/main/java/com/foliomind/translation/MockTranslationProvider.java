package com.foliomind.translation;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Mock translation adapter (ADR-005). Echoes a labelled placeholder and surfaces a warning so
 * callers know output is assistive, not certified. Real providers plug in behind the same port.
 */
@Component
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
