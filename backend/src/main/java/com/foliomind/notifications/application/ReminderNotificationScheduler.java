package com.foliomind.notifications.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Periodic reminder sweep (docs 07). Disabled by default; enable with
 * {@code foliomind.notifications.enabled=true}. In production this runs on a single leader or a
 * distributed scheduler to avoid duplicate sends.
 */
@Component
@ConditionalOnProperty(name = "foliomind.notifications.enabled", havingValue = "true")
public class ReminderNotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReminderNotificationScheduler.class);

    private final ReminderNotificationService service;

    public ReminderNotificationScheduler(ReminderNotificationService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${foliomind.notifications.poll-interval-ms:60000}")
    public void run() {
        int sent = service.processDue(Instant.now());
        if (sent > 0) {
            log.info("reminder notification sweep sent={}", sent);
        }
    }
}
