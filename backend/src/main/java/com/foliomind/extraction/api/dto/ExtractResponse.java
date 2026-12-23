package com.foliomind.extraction.api.dto;

import java.util.List;

/** Structured extraction response (API spec: POST /documents/{id}/extract). */
public record ExtractResponse(
        String documentId,
        List<ExtractedEntityDto> entities
) {
}
