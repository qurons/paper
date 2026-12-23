package com.foliomind.translation.api.dto;

import java.math.BigDecimal;

/** Source/target segment pair for comparison and correction. */
public record SegmentDto(
        String segmentId,
        String sourceText,
        String translatedText,
        BigDecimal confidence,
        String reviewStatus
) {
}
