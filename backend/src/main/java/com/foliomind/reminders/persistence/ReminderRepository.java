package com.foliomind.reminders.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReminderRepository extends JpaRepository<ReminderEntity, UUID> {

    List<ReminderEntity> findByOwnerUserIdOrderByDueAtAsc(UUID ownerUserId);

    Optional<ReminderEntity> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);

    /** Confirmed, still-scheduled reminders whose due time has passed and not yet notified. */
    @Query("""
            select r from ReminderEntity r
             where r.status = 'SCHEDULED'
               and r.userConfirmed = true
               and r.notifiedAt is null
               and r.dueAt <= :now
            """)
    List<ReminderEntity> findDueForNotification(@Param("now") Instant now);
}
