package com.foliomind.extraction.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * A structured fact extracted from a document, always carrying a page reference and supporting
 * evidence text (docs 12, FR-009). Confidence lets the UI flag low-certainty values for review.
 */
@Entity
@Table(name = "document_entity")
@Getter
@Setter
@NoArgsConstructor
public class DocumentEntityRecord {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "document_id", nullable = false, updatable = false)
    private UUID documentId;

    @Column(name = "entity_type", nullable = false)
    private String entityType;

    @Column(name = "normalized_value")
    private String normalizedValue;

    @Column(name = "raw_value", columnDefinition = "text")
    private String rawValue;

    @Column(name = "confidence")
    private BigDecimal confidence;

    @Column(name = "page_number")
    private Integer pageNumber;

    @Column(name = "evidence_text", columnDefinition = "text")
    private String evidenceText;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
    }
}
