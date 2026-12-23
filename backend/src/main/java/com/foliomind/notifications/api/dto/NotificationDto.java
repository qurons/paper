package com.foliomind.notifications.api.dto;

import java.time.Instant;

public record NotificationDto(
        String id,
        String title,
        String body,
        String deepLink,
        String status,
        Instant createdAt
) {
}
