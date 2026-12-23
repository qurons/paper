package com.foliomind.documents.persistence;

import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Owner-scoped access to documents. Every finder takes {@code ownerUserId} so cross-tenant
 * reads are impossible at the repository boundary (docs 08 §6, 13 §4). Never add an
 * unscoped finder here.
 */
public interface DocumentRepository extends JpaRepository<DocumentEntity, UUID> {

    Optional<DocumentEntity> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);

    List<DocumentEntity> findByOwnerUserId(UUID ownerUserId);

    @Query("""
            select d from DocumentEntity d
             where d.ownerUserId = :owner
               and d.status <> com.foliomind.documents.domain.DocumentStatus.DELETED
               and d.archived = :archived
             order by d.createdAt desc
            """)
    List<DocumentEntity> findVisibleByOwner(@Param("owner") UUID ownerUserId,
                                            @Param("archived") boolean archived,
                                            Pageable pageable);

    @Query("""
            select d from DocumentEntity d
             where d.ownerUserId = :owner
               and d.category = :category
               and d.status <> com.foliomind.documents.domain.DocumentStatus.DELETED
             order by d.createdAt desc
            """)
    List<DocumentEntity> findByOwnerAndCategory(@Param("owner") UUID ownerUserId,
                                                @Param("category") com.foliomind.documents.domain.DocumentCategory category,
                                                Pageable pageable);

    @Query("""
            select d from DocumentEntity d
             where d.ownerUserId = :owner
               and d.status <> com.foliomind.documents.domain.DocumentStatus.DELETED
               and lower(d.title) like lower(concat('%', :q, '%'))
             order by d.updatedAt desc
            """)
    List<DocumentEntity> searchByTitle(@Param("owner") UUID owner, @Param("q") String q, Pageable pageable);

    @Query("""
            select d from DocumentEntity d
            where d.ownerUserId = :owner
              and d.status <> com.foliomind.documents.domain.DocumentStatus.DELETED
            order by d.createdAt desc
            """)
    List<DocumentEntity> findRecentByOwner(@Param("owner") UUID ownerUserId, Pageable pageable);

    @Query("""
            select d from DocumentEntity d
            where d.ownerUserId = :owner
              and d.status = :status
            order by d.createdAt desc
            """)
    List<DocumentEntity> findByOwnerAndStatus(@Param("owner") UUID ownerUserId,
                                              @Param("status") DocumentStatus status,
                                              Pageable pageable);
}
