package com.foliomind.intelligence.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AiInteractionRepository extends JpaRepository<AiInteractionEntity, UUID> {

    @Query("""
            select count(a) from AiInteractionEntity a
             where a.ownerUserId = :owner
               and a.interactionType in :types
               and a.status = 'SUCCESS'
               and a.createdAt >= :since
            """)
    long countSince(@Param("owner") UUID owner, @Param("types") List<String> types,
                    @Param("since") Instant since);

    @Query("""
            select coalesce(sum(a.units), 0) from AiInteractionEntity a
             where a.ownerUserId = :owner
               and a.interactionType = :type
               and a.status = 'SUCCESS'
               and a.createdAt >= :since
            """)
    long sumUnitsSince(@Param("owner") UUID owner, @Param("type") String type,
                       @Param("since") Instant since);
}
