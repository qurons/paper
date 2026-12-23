package com.foliomind.identity.application;

import com.foliomind.identity.persistence.RevokedTokenEntity;
import com.foliomind.identity.persistence.RevokedTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Revokes bearer tokens by jti so a logged-out token is rejected even before it expires (docs 03/13).
 * A scheduled cleanup of expired entries is optional; entries are harmless once the token expires.
 */
@Service
public class TokenRevocationService {

    private final RevokedTokenRepository repository;

    public TokenRevocationService(RevokedTokenRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void revoke(String jti, Instant expiresAt) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        if (repository.existsById(jti)) {
            return;
        }
        RevokedTokenEntity e = new RevokedTokenEntity();
        e.setJti(jti);
        e.setExpiresAt(expiresAt != null ? expiresAt : Instant.now().plusSeconds(3600));
        repository.save(e);
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String jti) {
        return jti != null && repository.existsById(jti);
    }
}
