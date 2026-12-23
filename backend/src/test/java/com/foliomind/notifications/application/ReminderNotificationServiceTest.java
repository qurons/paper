package com.foliomind.notifications.application;

import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.notifications.persistence.NotificationEntity;
import com.foliomind.notifications.persistence.NotificationRepository;
import com.foliomind.reminders.persistence.ReminderEntity;
import com.foliomind.reminders.persistence.ReminderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ReminderNotificationServiceTest {

    @Autowired AppUserRepository userRepository;
    @Autowired ReminderRepository reminderRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired ReminderNotificationService service;

    private ReminderEntity reminder(UUID owner, String title, Instant dueAt, boolean confirmed) {
        ReminderEntity r = new ReminderEntity();
        r.setOwnerUserId(owner);
        r.setTitle(title);
        r.setDueAt(dueAt);
        r.setUserConfirmed(confirmed);
        r.setStatus("SCHEDULED");
        return reminderRepository.save(r);
    }

    @Test
    void sendsDueReminderOnceAndSkipsFuture() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("notif-" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();

        Instant now = Instant.now();
        ReminderEntity due = reminder(owner, "Renew passport", now.minus(1, ChronoUnit.HOURS), true);
        ReminderEntity future = reminder(owner, "Future task", now.plus(1, ChronoUnit.DAYS), true);
        ReminderEntity unconfirmed = reminder(owner, "Unconfirmed", now.minus(1, ChronoUnit.HOURS), false);

        int sent = service.processDue(now);
        assertThat(sent).isGreaterThanOrEqualTo(1);

        List<NotificationEntity> notifications = notificationRepository.findByOwnerUserIdOrderByCreatedAtDesc(owner);
        assertThat(notifications).anyMatch(n -> n.getReminderId().equals(due.getId()) && n.getStatus().equals("SENT"));

        assertThat(reminderRepository.findById(due.getId()).orElseThrow().getNotifiedAt()).isNotNull();
        assertThat(reminderRepository.findById(future.getId()).orElseThrow().getNotifiedAt()).isNull();
        assertThat(reminderRepository.findById(unconfirmed.getId()).orElseThrow().getNotifiedAt()).isNull();

        // Idempotent: re-running does not re-notify the already-notified reminder.
        int before = notifications.size();
        service.processDue(now.plusSeconds(60));
        assertThat(notificationRepository.findByOwnerUserIdOrderByCreatedAtDesc(owner)).hasSize(before);
    }
}
