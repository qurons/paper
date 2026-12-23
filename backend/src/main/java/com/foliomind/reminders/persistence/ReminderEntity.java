package com.foliomind.reminders.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Reminder created from a verified date (docs 04 FR-010, 12). A reminder derived from an extracted
 * date must be user-confirmed before it becomes active; timezone is stored for correct delivery.
 */
@Entity
@Table(name = "reminder")
@Getter
@Setter
@NoArgsConstructor
public class ReminderEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "owner_user_id", nullable = false, updatable = false)
    private UUID ownerUserId;

    @Column(name = "document_id")
    private UUID documentId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Column(name = "timezone")
    private String timezone;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "user_confirmed", nullable = false)
    private boolean userConfirmed;

    @Column(name = "notified_at")
    private Instant notifiedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) status = "SCHEDULED";
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
