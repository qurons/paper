package com.foliomind.translation.api.dto;

import java.util.List;

/** Translation job status + aggregated page warnings (docs 25 §6). */
public record TranslationJobDto(
        String jobId,
        String sourceDocumentId,
        String sourceLanguage,
        String targetLanguage,
        String mode,
        String status,
        int progress,
        List<String> warnings
) {
}
