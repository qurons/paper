package com.foliomind.shared.idempotency;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, String> {
  void deleteByCreatedAtBefore(Instant cutoff);
}
