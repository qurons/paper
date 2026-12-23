package com.foliomind.notifications;

import java.util.UUID;

/**
 * Push notification port (docs 08 §5, 07 platform adapters). Firebase Cloud Messaging on Android,
 * APNs on iOS. Never put document content in notification payloads (docs 13 §2) — reminders carry
 * user-authored titles only.
 */
public interface NotificationPort {

    SendResult send(NotificationMessage message);

    record NotificationMessage(UUID userId, String title, String body, String deepLink) {
    }

    record SendResult(boolean delivered, String providerMessageId) {
    }
}
