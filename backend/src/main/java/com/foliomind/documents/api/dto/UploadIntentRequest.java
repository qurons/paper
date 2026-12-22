package com.foliomind.documents.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Create upload intent request (API spec §3). The client computes the checksum; the server
 * validates file metadata independently of client declarations (docs 11 §5).
 */
public record UploadIntentRequest(
        @NotBlank @Pattern(regexp = "^[^/\\\\]+$", message = "fileName must not contain path separators")
        String fileName,

        @NotBlank String contentType,

        @NotNull @Min(1) Long sizeBytes,

        @Pattern(regexp = "^[0-9a-fA-F]{64}$", message = "sha256 must be a 64-char hex digest")
        String sha256
) {
}
