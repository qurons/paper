package com.foliomind.billing.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionEntitlementRepository extends JpaRepository<SubscriptionEntitlementEntity, UUID> {

    List<SubscriptionEntitlementEntity> findByOwnerUserId(UUID ownerUserId);

    Optional<SubscriptionEntitlementEntity> findByOwnerUserIdAndPlatformAndExternalTransactionRef(
            UUID ownerUserId, String platform, String externalTransactionRef);

    @Query("""
            select e from SubscriptionEntitlementEntity e
             where e.ownerUserId = :owner
               and e.status = 'ACTIVE'
               and (e.validUntil is null or e.validUntil > CURRENT_TIMESTAMP)
            """)
    List<SubscriptionEntitlementEntity> findActive(@Param("owner") UUID ownerUserId);
}
