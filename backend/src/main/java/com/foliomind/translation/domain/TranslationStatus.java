package com.foliomind.translation.domain;

/**
 * Translation job lifecycle (SDD §6).
 * QUEUED -> EXTRACTING -> DETECTING_LAYOUT -> TRANSLATING -> RECONSTRUCTING -> VALIDATING
 *        -> REVIEW_REQUIRED | COMPLETED | FAILED | CANCELLED
 */
public enum TranslationStatus {
    QUEUED,
    EXTRACTING,
    DETECTING_LAYOUT,
    TRANSLATING,
    RECONSTRUCTING,
    VALIDATING,
    REVIEW_REQUIRED,
    COMPLETED,
    FAILED,
    CANCELLED;

    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED || this == CANCELLED;
    }
}
