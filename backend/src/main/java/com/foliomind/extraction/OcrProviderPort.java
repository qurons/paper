package com.foliomind.extraction;

import java.util.List;

/**
 * OCR port (docs 08 §5, 10 §3). Implementations may be on-device or server. Confidence and
 * language are returned where available; low-confidence regions must be marked, never fabricated.
 */
public interface OcrProviderPort {

    OcrDocumentResult recognize(String objectKey, int pageCount);

    record OcrPageResult(int pageNumber, String text, String languageCode, Double confidence) {
    }

    record OcrDocumentResult(List<OcrPageResult> pages, String engine, String engineVersion) {
    }
}
