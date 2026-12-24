package com.foliomind.extraction;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foliomind.ingestion.storage.ObjectStoragePort;
import com.foliomind.shared.config.AiProviderProperties;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Google Cloud Vision OCR adapter (ADR-005). Active when {@code foliomind.ai.provider=google}.
 * Fetches the stored object bytes and runs TEXT_DETECTION. Image pages are supported directly;
 * multi-page PDF page rendering is a tracked follow-up.
 */
@Component
@ConditionalOnProperty(name = "foliomind.ai.provider", havingValue = "google")
public class GoogleVisionOcrProvider implements OcrProviderPort {

  private final AiProviderProperties props;
  private final ObjectMapper mapper;
  private final ObjectStoragePort storage;
  private final RestClient restClient;

  public GoogleVisionOcrProvider(
      AiProviderProperties props, ObjectMapper mapper, ObjectStoragePort storage) {
    this.props = props;
    this.mapper = mapper;
    this.storage = storage;
    this.restClient = RestClient.create();
  }

  @Override
  public OcrDocumentResult recognize(String objectKey, int pageCount) {
    ObjectStoragePort.PresignedUrl dl =
        storage.generateDownloadUrl(objectKey, Duration.ofMinutes(5));
    byte[] bytes = restClient.get().uri(dl.url()).retrieve().body(byte[].class);
    if (bytes == null) bytes = new byte[0];
    String b64 = Base64.getEncoder().encodeToString(bytes);

    String body =
        "{\"requests\":[{\"image\":{\"content\":\""
            + b64
            + "\"},\"features\":[{\"type\":\"TEXT_DETECTION\"}]}]}";
    String url = props.visionEndpoint() + "/v1/images:annotate?key=" + props.apiKey();

    String raw =
        restClient
            .post()
            .uri(url)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .body(String.class);

    String text = parseVision(raw, mapper);
    List<OcrPageResult> pages = List.of(new OcrPageResult(1, text, null, null));
    return new OcrDocumentResult(pages, "google-vision", "v1");
  }

  /** Extracts responses[0].fullTextAnnotation.text (falls back to textAnnotations[0]). Static. */
  public static String parseVision(String json, ObjectMapper mapper) {
    try {
      JsonNode root = mapper.readTree(json);
      JsonNode resp0 = root.path("responses").path(0);
      String full = resp0.path("fullTextAnnotation").path("text").asText("");
      if (!full.isBlank()) return full;
      return resp0.path("textAnnotations").path(0).path("description").asText("");
    } catch (Exception e) {
      return "";
    }
  }
}
