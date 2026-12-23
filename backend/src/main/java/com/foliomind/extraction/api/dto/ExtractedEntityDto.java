package com.foliomind.extraction.api.dto;

import java.math.BigDecimal;

/** A single extracted structured fact with source reference (FR-009). */
public record ExtractedEntityDto(
        String id,
        String entityType,
        String normalizedValue,
        String rawValue,
        BigDecimal confidence,
        Integer pageNumber,
        String evidenceText
) {
}
