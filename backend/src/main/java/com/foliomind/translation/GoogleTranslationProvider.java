package com.foliomind.translation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foliomind.shared.config.AiProviderProperties;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Google Cloud Translation adapter (ADR-005). Active when {@code foliomind.ai.provider=google}.
 * Translates a segment while preserving it as assistive output (not certified). Numbers/names are
 * preserved by the caller's protected-token rules.
 */
@Component
@ConditionalOnProperty(name = "foliomind.ai.provider", havingValue = "google")
public class GoogleTranslationProvider implements TranslationProviderPort {

  private final AiProviderProperties props;
  private final ObjectMapper mapper;
  private final RestClient restClient;

  public GoogleTranslationProvider(AiProviderProperties props, ObjectMapper mapper) {
    this.props = props;
    this.mapper = mapper;
    this.restClient = RestClient.create();
  }

  @Override
  public TranslationResult translate(TranslationRequest request) {
    String url = props.translateEndpoint() + "/language/translate/v2?key=" + props.apiKey();
    StringBuilder body = new StringBuilder("{\"q\":");
    body.append(jsonString(request.sourceText()));
    body.append(",\"target\":").append(jsonString(request.targetLanguage()));
    if (request.sourceLanguage() != null && !request.sourceLanguage().isBlank()) {
      body.append(",\"source\":").append(jsonString(request.sourceLanguage()));
    }
    body.append(",\"format\":\"text\"}");

    String raw =
        restClient
            .post()
            .uri(url)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body.toString())
            .retrieve()
            .body(String.class);

    String text = parseTranslation(raw, mapper);
    return new TranslationResult(
        text, null, List.of("provider=google", "not_certified_translation"));
  }

  /** Extracts data.translations[0].translatedText. Static for testing. */
  public static String parseTranslation(String json, ObjectMapper mapper) {
    try {
      JsonNode root = mapper.readTree(json);
      return root.path("data").path("translations").path(0).path("translatedText").asText("");
    } catch (Exception e) {
      return "";
    }
  }

  private static String jsonString(String s) {
    if (s == null) return "null";
    StringBuilder sb = new StringBuilder("\"");
    for (char c : s.toCharArray()) {
      switch (c) {
        case '"' -> sb.append("\\\"");
        case '\\' -> sb.append("\\\\");
        case '\n' -> sb.append("\\n");
        case '\r' -> sb.append("\\r");
        case '\t' -> sb.append("\\t");
        default -> {
          if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
          else sb.append(c);
        }
      }
    }
    return sb.append('"').toString();
  }
}
