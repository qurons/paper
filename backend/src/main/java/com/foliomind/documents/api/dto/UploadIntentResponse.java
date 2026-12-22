package com.foliomind.documents.api.dto;

import java.time.Instant;
import java.util.Map;

/** Create upload intent response (API spec §3). Never expose raw object-storage keys. */
public record UploadIntentResponse(
        String documentId,
        String uploadUrl,
        Instant expiresAt,
        Map<String, String> requiredHeaders
) {
}
