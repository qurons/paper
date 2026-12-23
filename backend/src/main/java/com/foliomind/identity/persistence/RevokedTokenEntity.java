package com.foliomind.identity.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Server-side denylist of revoked JWT ids (jti) for logout/session revocation (docs 03 §3, 13 §2).
 * Entries only need to survive until the token's natural expiry.
 */
@Entity
@Table(name = "revoked_token")
@Getter
@Setter
@NoArgsConstructor
public class RevokedTokenEntity {

    @Id
    @Column(name = "jti", nullable = false, updatable = false)
    private String jti;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at", nullable = false, updatable = false)
    private Instant revokedAt;

    @PrePersist
    void onCreate() {
        if (revokedAt == null) revokedAt = Instant.now();
    }
}
