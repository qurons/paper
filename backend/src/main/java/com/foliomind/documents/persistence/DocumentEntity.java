package com.foliomind.documents.persistence;

import com.foliomind.documents.domain.DocumentCategory;
import com.foliomind.documents.domain.DocumentStatus;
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
 * Document metadata aggregate root. The original object is immutable and referenced by
 * {@code objectKey}/{@code checksumSha256}; derived artifacts (translations) are separate
 * (ADR-006). Every query must be owner-scoped (docs 08/12/13).
 */
@Entity
@Table(name = "document")
@Getter
@Setter
@NoArgsConstructor
public class DocumentEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "owner_user_id", nullable = false, updatable = false)
    private UUID ownerUserId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "original_file_name", nullable = false)
    private String originalFileName;

    @Column(name = "mime_type", nullable = false)
    private String mimeType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "checksum_sha256")
    private String checksumSha256;

    @Column(name = "object_key")
    private String objectKey;

    @Column(name = "object_version")
    private String objectVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DocumentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "category")
    private DocumentCategory category;

    @Column(name = "archived", nullable = false)
    private boolean archived;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public static DocumentEntity newCreated(UUID ownerUserId, String title, String originalFileName,
                                            String mimeType, long sizeBytes) {
        DocumentEntity d = new DocumentEntity();
        d.id = UUID.randomUUID();
        d.ownerUserId = ownerUserId;
        d.title = title;
        d.originalFileName = originalFileName;
        d.mimeType = mimeType;
        d.sizeBytes = sizeBytes;
        d.status = DocumentStatus.CREATED;
        return d;
    }

    /**
     * Transition to a new status, enforcing the domain state machine.
     *
     * @throws IllegalStateException if the transition is not allowed
     */
    public void transitionTo(DocumentStatus target) {
        if (status == null) {
            throw new IllegalStateException("Document status is not initialized");
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Illegal document transition " + status + " -> " + target);
        }
        this.status = target;
    }

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) {
            status = DocumentStatus.CREATED;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
