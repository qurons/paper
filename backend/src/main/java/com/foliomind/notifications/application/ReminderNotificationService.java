package com.foliomind.notifications.application;

import com.foliomind.notifications.NotificationPort;
import com.foliomind.notifications.persistence.NotificationEntity;
import com.foliomind.notifications.persistence.NotificationRepository;
import com.foliomind.reminders.persistence.ReminderEntity;
import com.foliomind.reminders.persistence.ReminderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Sends notifications for reminders whose due time has passed (docs 04 FR-010, 07). Idempotent:
 * a reminder is marked {@code notifiedAt} so it is not sent twice. Payloads contain only the
 * user-authored reminder title, never document content.
 */
@Service
public class ReminderNotificationService {

    private static final Logger log = LoggerFactory.getLogger(ReminderNotificationService.class);
    private static final String CHANNEL = "mock";

    private final ReminderRepository reminderRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationPort notificationPort;

    public ReminderNotificationService(ReminderRepository reminderRepository,
                                       NotificationRepository notificationRepository,
                                       NotificationPort notificationPort) {
        this.reminderRepository = reminderRepository;
        this.notificationRepository = notificationRepository;
        this.notificationPort = notificationPort;
    }

    @Transactional
    public int processDue(Instant now) {
        List<ReminderEntity> due = reminderRepository.findDueForNotification(now);
        for (ReminderEntity r : due) {
            NotificationPort.NotificationMessage message = new NotificationPort.NotificationMessage(
                    r.getOwnerUserId(),
                    "Reminder: " + r.getTitle(),
                    "Due " + r.getDueAt(),
                    "foliomind://reminders/" + r.getId());

            NotificationPort.SendResult result = notificationPort.send(message);

            NotificationEntity n = new NotificationEntity();
            n.setOwnerUserId(r.getOwnerUserId());
            n.setReminderId(r.getId());
            n.setChannel(CHANNEL);
            n.setTitle(message.title());
            n.setBody(message.body());
            n.setDeepLink(message.deepLink());
            n.setStatus(result.delivered() ? "SENT" : "FAILED");
            n.setProviderMessageId(result.providerMessageId());
            n.setSentAt(now);
            notificationRepository.save(n);

            r.setNotifiedAt(now);
            reminderRepository.save(r);
        }
        if (!due.isEmpty()) {
            log.info("reminder notifications sent count={}", due.size());
        }
        return due.size();
    }
}
