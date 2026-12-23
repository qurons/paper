package com.foliomind.processing.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Relays unpublished transactional-outbox events (SDD §4). Disabled by default; enable with {@code
 * foliomind.outbox.enabled=true}. The foundation marks events published and logs; production
 * replaces the log with a broker/webhook delivery, keeping at-least-once semantics via the outbox
 * table.
 */
@Component
@ConditionalOnProperty(name = "foliomind.outbox.enabled", havingValue = "true")
public class OutboxPublisher {

  private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

  private final OutboxService outboxService;

  public OutboxPublisher(OutboxService outboxService) {
    this.outboxService = outboxService;
  }

  @Scheduled(fixedDelayString = "${foliomind.outbox.poll-interval-ms:5000}")
  public void publish() {
    int published = outboxService.publishPending();
    if (published > 0) {
      log.info("outbox published count={}", published);
    }
  }
}
