package com.foliomind.documents.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Document processing state machine (SDD §3).
 *
 * <pre>
 * CREATED -> UPLOAD_PENDING -> UPLOADED -> QUEUED -> PROCESSING -> READY
 * Failure states: UPLOAD_FAILED, VALIDATION_FAILED, PROCESSING_FAILED, PARTIALLY_READY
 * Deletion:       READY/*_FAILED -> DELETION_PENDING -> DELETED
 * </pre>
 *
 * Transitions are enforced here; clients can never set arbitrary statuses (SDD §3).
 */
public enum DocumentStatus {
    CREATED,
    UPLOAD_PENDING,
    UPLOADED,
    QUEUED,
    PROCESSING,
    PARTIALLY_READY,
    READY,
    UPLOAD_FAILED,
    VALIDATION_FAILED,
    PROCESSING_FAILED,
    DELETION_PENDING,
    DELETED;

    private static final Map<DocumentStatus, Set<DocumentStatus>> TRANSITIONS = Map.ofEntries(
            Map.entry(CREATED, EnumSet.of(UPLOAD_PENDING, VALIDATION_FAILED, DELETION_PENDING)),
            Map.entry(UPLOAD_PENDING, EnumSet.of(UPLOADED, UPLOAD_FAILED, DELETION_PENDING)),
            Map.entry(UPLOADED, EnumSet.of(QUEUED, VALIDATION_FAILED, DELETION_PENDING)),
            Map.entry(QUEUED, EnumSet.of(PROCESSING, DELETION_PENDING)),
            Map.entry(PROCESSING, EnumSet.of(READY, PARTIALLY_READY, PROCESSING_FAILED, DELETION_PENDING)),
            Map.entry(PARTIALLY_READY, EnumSet.of(PROCESSING, QUEUED, READY, DELETION_PENDING)),
            Map.entry(READY, EnumSet.of(PROCESSING, QUEUED, DELETION_PENDING)),
            Map.entry(UPLOAD_FAILED, EnumSet.of(UPLOAD_PENDING, DELETION_PENDING)),
            Map.entry(VALIDATION_FAILED, EnumSet.of(UPLOAD_PENDING, DELETION_PENDING)),
            Map.entry(PROCESSING_FAILED, EnumSet.of(PROCESSING, QUEUED, DELETION_PENDING)),
            Map.entry(DELETION_PENDING, EnumSet.of(DELETED)),
            Map.entry(DELETED, EnumSet.noneOf(DocumentStatus.class))
    );

    public boolean canTransitionTo(DocumentStatus target) {
        return allowedTargets().contains(target);
    }

    public Set<DocumentStatus> allowedTargets() {
        return TRANSITIONS.getOrDefault(this, Collections.emptySet());
    }

    public boolean isTerminal() {
        return this == DELETED;
    }

    /** True when the document is safe to serve AI/search/translation operations. */
    public boolean isProcessable() {
        return this == READY || this == PARTIALLY_READY;
    }

    /** Retryable failure states that a worker may re-drive. */
    public boolean isRetryableFailure() {
        return this == UPLOAD_FAILED || this == VALIDATION_FAILED || this == PROCESSING_FAILED;
    }
}
