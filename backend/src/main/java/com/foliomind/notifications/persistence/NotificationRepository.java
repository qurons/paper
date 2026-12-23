package com.foliomind.notifications.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {
  List<NotificationEntity> findByOwnerUserIdOrderByCreatedAtDesc(UUID ownerUserId);
}
