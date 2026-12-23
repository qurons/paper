package com.foliomind.notifications.api;

import com.foliomind.notifications.persistence.NotificationRepository;
import com.foliomind.shared.security.CurrentUserProvider;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Notification list endpoint (Activity timeline, docs 26 §4.10). Owner-scoped. */
@RestController
@RequestMapping("/api/v1/me/notifications")
public class NotificationController {

  private final NotificationRepository notificationRepository;
  private final CurrentUserProvider currentUser;

  public NotificationController(
      NotificationRepository notificationRepository, CurrentUserProvider currentUser) {
    this.notificationRepository = notificationRepository;
    this.currentUser = currentUser;
  }

  @GetMapping
  public List<com.foliomind.notifications.api.dto.NotificationDto> list() {
    return notificationRepository
        .findByOwnerUserIdOrderByCreatedAtDesc(currentUser.requireUserId())
        .stream()
        .map(
            n ->
                new com.foliomind.notifications.api.dto.NotificationDto(
                    n.getId().toString(),
                    n.getTitle(),
                    n.getBody(),
                    n.getDeepLink(),
                    n.getStatus(),
                    n.getCreatedAt()))
        .toList();
  }
}
