package com.foliomind.documents.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentStatusTest {

    @Test
    void followsHappyPath() {
        assertThat(DocumentStatus.CREATED.canTransitionTo(DocumentStatus.UPLOAD_PENDING)).isTrue();
        assertThat(DocumentStatus.UPLOAD_PENDING.canTransitionTo(DocumentStatus.UPLOADED)).isTrue();
        assertThat(DocumentStatus.UPLOADED.canTransitionTo(DocumentStatus.QUEUED)).isTrue();
        assertThat(DocumentStatus.QUEUED.canTransitionTo(DocumentStatus.PROCESSING)).isTrue();
        assertThat(DocumentStatus.PROCESSING.canTransitionTo(DocumentStatus.READY)).isTrue();
    }

    @Test
    void rejectsIllegalTransitions() {
        // Cannot jump straight from CREATED to READY.
        assertThat(DocumentStatus.CREATED.canTransitionTo(DocumentStatus.READY)).isFalse();
        // Cannot go back from READY to UPLOADED.
        assertThat(DocumentStatus.READY.canTransitionTo(DocumentStatus.UPLOADED)).isFalse();
    }

    @Test
    void deletionIsReachableFromReadyAndFailures() {
        assertThat(DocumentStatus.READY.canTransitionTo(DocumentStatus.DELETION_PENDING)).isTrue();
        assertThat(DocumentStatus.PROCESSING_FAILED.canTransitionTo(DocumentStatus.DELETION_PENDING)).isTrue();
        assertThat(DocumentStatus.DELETION_PENDING.canTransitionTo(DocumentStatus.DELETED)).isTrue();
    }

    @Test
    void deletedIsTerminal() {
        assertThat(DocumentStatus.DELETED.isTerminal()).isTrue();
        assertThat(DocumentStatus.DELETED.allowedTargets()).isEmpty();
    }

    @Test
    void processableAndRetryableFlags() {
        assertThat(DocumentStatus.READY.isProcessable()).isTrue();
        assertThat(DocumentStatus.PARTIALLY_READY.isProcessable()).isTrue();
        assertThat(DocumentStatus.QUEUED.isProcessable()).isFalse();
        assertThat(DocumentStatus.PROCESSING_FAILED.isRetryableFailure()).isTrue();
    }
}
