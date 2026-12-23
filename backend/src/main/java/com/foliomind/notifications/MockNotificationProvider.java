package com.foliomind.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mock notification provider for local dev/tests (ADR-005). Logs delivery metadata only (never
 * notification body) and returns a generated message id. Replace with FCM behind the same port.
 */
@Component
public class MockNotificationProvider implements NotificationPort {

    private static final Logger log = LoggerFactory.getLogger(MockNotificationProvider.class);

    @Override
    public SendResult send(NotificationMessage message) {
        log.info("notification delivered userId={} channel=mock", message.userId());
        return new SendResult(true, "mock-msg-" + UUID.randomUUID());
    }
}
