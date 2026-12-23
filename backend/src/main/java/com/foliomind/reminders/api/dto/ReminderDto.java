package com.foliomind.reminders.api.dto;

import com.foliomind.reminders.persistence.ReminderEntity;

import java.time.Instant;

public record ReminderDto(
        String id,
        String title,
        Instant dueAt,
        String timezone,
        String status,
        boolean userConfirmed,
        String documentId
) {
    public static ReminderDto from(ReminderEntity r) {
        return new ReminderDto(
                r.getId().toString(),
                r.getTitle(),
                r.getDueAt(),
                r.getTimezone(),
                r.getStatus(),
                r.isUserConfirmed(),
                r.getDocumentId() == null ? null : r.getDocumentId().toString());
    }
}
