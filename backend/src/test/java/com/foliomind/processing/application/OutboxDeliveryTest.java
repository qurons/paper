package com.foliomind.processing.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.foliomind.processing.persistence.OutboxEventEntity;
import com.foliomind.processing.persistence.OutboxEventRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class OutboxDeliveryTest {

  @Autowired OutboxService outbox;
  @Autowired OutboxEventRepository repository;

  private OutboxEventEntity event(UUID aggregateId) {
    return repository.findByAggregateId(aggregateId).get(0);
  }

  @Test
  void publishIsIdempotentAndOnlyNewEventsAreRepublished() {
    UUID agg1 = UUID.randomUUID();
    outbox.append("document", agg1, "E1", "{}");
    assertThat(event(agg1).getPublishedAt()).isNull();

    int first = outbox.publishPending();
    assertThat(first).isGreaterThanOrEqualTo(1);
    Instant published1 = event(agg1).getPublishedAt();
    assertThat(published1).isNotNull();

    // Re-running publish must NOT re-publish an already-delivered event (delivery idempotency).
    outbox.publishPending();
    assertThat(event(agg1).getPublishedAt()).isEqualTo(published1);

    // A newly appended event is picked up by the next publish (re-publish only new events).
    UUID agg2 = UUID.randomUUID();
    outbox.append("document", agg2, "E2", "{}");
    outbox.publishPending();
    assertThat(event(agg2).getPublishedAt()).isNotNull();
  }
}
