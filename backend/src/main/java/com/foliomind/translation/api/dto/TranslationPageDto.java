package com.foliomind.translation.api.dto;

import java.util.List;

/** Page preview with fidelity status, warnings and segments (docs 25 §6). */
public record TranslationPageDto(
        int pageNumber,
        String fidelityStatus,
        List<String> warnings,
        List<SegmentDto> segments
) {
}
