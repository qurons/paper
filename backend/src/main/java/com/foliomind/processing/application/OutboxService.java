package com.foliomind.processing.application;

import com.foliomind.processing.persistence.OutboxEventEntity;
import com.foliomind.processing.persistence.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Appends outbox events within the caller's transaction and (in production) a publisher relays
 * them. The foundation logs publication rather than requiring a broker (docs 08 §4).
 */
@Service
public class OutboxService {

    private static final Logger log = LoggerFactory.getLogger(OutboxService.class);

    private final OutboxEventRepository repository;

    public OutboxService(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void append(String aggregateType, UUID aggregateId, String eventType, String payload) {
        OutboxEventEntity e = new OutboxEventEntity();
        e.setAggregateType(aggregateType);
        e.setAggregateId(aggregateId);
        e.setEventType(eventType);
        e.setPayload(payload == null ? "{}" : payload);
        repository.save(e);
    }

    @Transactional
    public int publishPending() {
        List<OutboxEventEntity> pending = repository.findUnpublished();
        Instant now = Instant.now();
        for (OutboxEventEntity e : pending) {
            // Replace with a real publisher (broker/webhook). Never log document content.
            log.info("outbox publish aggregate={} type={}", e.getAggregateType(), e.getEventType());
            e.setPublishedAt(now);
        }
        repository.saveAll(pending);
        return pending.size();
    }
}
