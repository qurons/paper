package com.foliomind.documents.api.dto;

import com.foliomind.documents.persistence.DocumentEntity;

import java.time.Instant;
import java.util.List;

/** Public document representation. Excludes object keys and internal fields. */
public record DocumentDto(
        String id,
        String title,
        String originalFileName,
        String mimeType,
        long sizeBytes,
        String status,
        String category,
        List<String> tags,
        boolean archived,
        Instant createdAt,
        Instant updatedAt
) {
    public static DocumentDto from(DocumentEntity d, List<String> tags) {
        return new DocumentDto(
                d.getId().toString(),
                d.getTitle(),
                d.getOriginalFileName(),
                d.getMimeType(),
                d.getSizeBytes(),
                d.getStatus().name(),
                d.getCategory() == null ? null : d.getCategory().name(),
                tags == null ? List.of() : tags,
                d.isArchived(),
                d.getCreatedAt(),
                d.getUpdatedAt());
    }
}
