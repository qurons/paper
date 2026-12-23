package com.foliomind.translation.persistence;

import com.foliomind.translation.domain.TranslationMode;
import com.foliomind.translation.domain.TranslationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Translation job aggregate root (docs 25 §7). Never mutates the source document; outputs are
 * derived artifacts with lineage. Stores provider/model/version and idempotency for safe retries.
 */
@Entity
@Table(name = "translation_job")
@Getter
@Setter
@NoArgsConstructor
public class TranslationJobEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "source_document_id", nullable = false, updatable = false)
    private UUID sourceDocumentId;

    @Column(name = "source_version_id")
    private String sourceVersionId;

    @Column(name = "target_language", nullable = false)
    private String targetLanguage;

    @Column(name = "source_language")
    private String sourceLanguage;

    @Enumerated(EnumType.STRING)
    @Column(name = "mode", nullable = false)
    private TranslationMode mode;

    @Column(name = "options_json", columnDefinition = "text")
    private String optionsJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TranslationStatus status;

    @Column(name = "progress", nullable = false)
    private int progress;

    @Column(name = "error_code")
    private String errorCode;

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
        Instant now = Instant.now();
        createdAt = now;
        if (status == null) status = TranslationStatus.QUEUED;
    }

    @PreUpdate
    void onUpdate() {
    }
}
