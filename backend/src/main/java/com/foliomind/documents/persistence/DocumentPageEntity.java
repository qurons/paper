package com.foliomind.documents.persistence;

import com.foliomind.documents.domain.DocumentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Per-page OCR / extraction output (docs 12, 10 §4). Retains engine/version, language,
 * confidence and status so extraction failure can be distinguished from empty content.
 */
@Entity
@Table(name = "document_page")
@Getter
@Setter
@NoArgsConstructor
public class DocumentPageEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "document_id", nullable = false, updatable = false)
    private UUID documentId;

    @Column(name = "page_number", nullable = false)
    private int pageNumber;

    @Column(name = "extracted_text", columnDefinition = "text")
    private String extractedText;

    @Column(name = "language_code")
    private String languageCode;

    @Column(name = "ocr_confidence")
    private BigDecimal ocrConfidence;

    @Column(name = "extraction_engine")
    private String extractionEngine;

    @Column(name = "extraction_version")
    private String extractionVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DocumentStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (status == null) {
            status = DocumentStatus.PROCESSING;
        }
    }
}
