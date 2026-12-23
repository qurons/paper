package com.foliomind.documents.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DocumentPageRepository extends JpaRepository<DocumentPageEntity, UUID> {

    List<DocumentPageEntity> findByDocumentIdOrderByPageNumberAsc(UUID documentId);

    void deleteByDocumentId(UUID documentId);

    /**
     * Portable lexical search over extracted text, scoped by owner. In production this is
     * replaced by a PostgreSQL full-text GIN index (docs 12 §3); the JPQL form keeps the
     * foundation testable across databases.
     */
    @Query("""
            select p from DocumentPageEntity p, DocumentEntity d
             where p.documentId = d.id
               and d.ownerUserId = :owner
               and d.status <> com.foliomind.documents.domain.DocumentStatus.DELETED
               and lower(p.extractedText) like lower(concat('%', :q, '%'))
             order by d.updatedAt desc
            """)
    List<DocumentPageEntity> searchByText(@Param("owner") UUID owner, @Param("q") String q);
}
