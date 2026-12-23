package com.foliomind.reminders.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** Create reminder (API spec). {@code userConfirmed} must be true for extraction-derived dates. */
public record CreateReminderRequest(
        @NotBlank String title,
        @NotNull Instant dueAt,
        String timezone,
        String documentId,
        boolean userConfirmed
) {
}
