package com.foliomind.reminders.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReminderRepository extends JpaRepository<ReminderEntity, UUID> {

    List<ReminderEntity> findByOwnerUserIdOrderByDueAtAsc(UUID ownerUserId);

    Optional<ReminderEntity> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);
}
