package com.foliomind.intelligence;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foliomind.extraction.GoogleVisionOcrProvider;
import com.foliomind.translation.GoogleTranslationProvider;
import org.junit.jupiter.api.Test;

class GoogleProviderParsingTest {

  private final ObjectMapper mapper = new ObjectMapper();

  @Test
  void parsesGeminiTextFromCandidates() {
    String json =
        "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"The warranty \"},"
            + "{\"text\":\"ends 2027.\"}]}}]}";
    assertThat(GeminiLlmProvider.parseGeminiText(json, mapper))
        .isEqualTo("The warranty ends 2027.");
  }

  @Test
  void geminiEmptyWhenNoCandidates() {
    assertThat(GeminiLlmProvider.parseGeminiText("{\"candidates\":[]}", mapper)).isEmpty();
    assertThat(GeminiLlmProvider.parseGeminiText("not-json", mapper)).isEmpty();
  }

  @Test
  void parsesTranslationText() {
    String json =
        "{\"data\":{\"translations\":[{\"translatedText\":\"Гарантия\",\"detectedSourceLanguage\":\"en\"}]}}";
    assertThat(GoogleTranslationProvider.parseTranslation(json, mapper)).isEqualTo("Гарантия");
  }

  @Test
  void parsesVisionFullTextThenFallback() {
    String full = "{\"responses\":[{\"fullTextAnnotation\":{\"text\":\"Hello\\nWorld\"}}]}";
    assertThat(GoogleVisionOcrProvider.parseVision(full, mapper)).isEqualTo("Hello\nWorld");

    String fallback = "{\"responses\":[{\"textAnnotations\":[{\"description\":\"Fallback\"}]}]}";
    assertThat(GoogleVisionOcrProvider.parseVision(fallback, mapper)).isEqualTo("Fallback");
  }
}
