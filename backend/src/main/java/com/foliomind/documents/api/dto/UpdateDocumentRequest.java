package com.foliomind.documents.api.dto;

import jakarta.validation.constraints.NotBlank;

/** Rename / metadata update (API spec: PATCH /documents/{id}). Category is optional. */
public record UpdateDocumentRequest(
        @NotBlank String title,
        String category
) {
}
