package com.foliomind.identity.persistence;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RevokedTokenRepository extends JpaRepository<RevokedTokenEntity, String> {
  void deleteByExpiresAtBefore(Instant cutoff);
}
