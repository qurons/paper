package com.foliomind.documents.api.dto;

import jakarta.validation.constraints.NotBlank;

/** Rename / metadata update (API spec: PATCH /documents/{id}). */
public record UpdateDocumentRequest(
        @NotBlank String title
) {
}
