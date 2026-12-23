package com.foliomind.privacy.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConsentRecordRepository extends JpaRepository<ConsentRecordEntity, UUID> {

  @Query(
      """
            select count(c) > 0 from ConsentRecordEntity c
            where c.userId = :user
              and c.consentType = :type
              and c.granted = true
              and c.revokedAt is null
            """)
  boolean hasActiveConsent(@Param("user") UUID userId, @Param("type") String consentType);
}
