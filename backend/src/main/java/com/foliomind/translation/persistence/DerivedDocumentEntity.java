package com.foliomind.translation.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** Derived translated artifact linked to source document + job (ADR-006, docs 25 §7). */
@Entity
@Table(name = "derived_document")
@Getter
@Setter
@NoArgsConstructor
public class DerivedDocumentEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "source_document_id", nullable = false, updatable = false)
    private UUID sourceDocumentId;

    @Column(name = "translation_job_id")
    private UUID translationJobId;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "format", nullable = false)
    private String format;

    @Column(name = "checksum")
    private String checksum;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }
}
