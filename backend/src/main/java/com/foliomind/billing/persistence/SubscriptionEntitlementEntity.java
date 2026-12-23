package com.foliomind.billing.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Server-authoritative entitlement (docs 08 §6, 30 §5). The mobile app is never the source of
 * truth for paid status. Handles pending/active/expired/refunded/revoked lifecycle states.
 */
@Entity
@Table(name = "subscription_entitlement")
@Getter
@Setter
@NoArgsConstructor
public class SubscriptionEntitlementEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "owner_user_id", nullable = false, updatable = false)
    private UUID ownerUserId;

    @Column(name = "platform", nullable = false)
    private String platform;

    @Column(name = "product_id")
    private String productId;

    @Column(name = "tier", nullable = false)
    private String tier;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "valid_until")
    private Instant validUntil;

    @Column(name = "source_store")
    private String sourceStore;

    @Column(name = "external_transaction_ref")
    private String externalTransactionRef;

    @Column(name = "last_verified_at")
    private Instant lastVerifiedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
        Instant now = Instant.now();
        updatedAt = now;
        if (status == null) status = "ACTIVE";
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
