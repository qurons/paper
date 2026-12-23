package com.foliomind.identity.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface RevokedTokenRepository extends JpaRepository<RevokedTokenEntity, String> {
    void deleteByExpiresAtBefore(Instant cutoff);
}
