package com.foliomind.extraction;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Deterministic mock OCR adapter for local development and tests (ADR-005). Replace with a real
 * engine behind the same port once benchmarked. Never fabricates high-confidence text. Active when
 * {@code foliomind.ai.provider=mock} or unset.
 */
@Component
@ConditionalOnProperty(name = "foliomind.ai.provider", havingValue = "mock", matchIfMissing = true)
public class MockOcrProvider implements OcrProviderPort {

  @Override
  public OcrDocumentResult recognize(String objectKey, int pageCount) {
    List<OcrPageResult> pages = new ArrayList<>();
    int pagesToMock = Math.max(1, Math.min(pageCount, 3));
    for (int i = 1; i <= pagesToMock; i++) {
      pages.add(new OcrPageResult(i, "[mock OCR] page " + i + " placeholder text", "en", 0.0));
    }
    return new OcrDocumentResult(pages, "mock-ocr", "0.1");
  }
}
