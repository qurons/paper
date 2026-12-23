package com.foliomind.documents.persistence;

import com.foliomind.search.TextSearchHit;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentPageRepository extends JpaRepository<DocumentPageEntity, UUID> {

  List<DocumentPageEntity> findByDocumentIdOrderByPageNumberAsc(UUID documentId);

  void deleteByDocumentId(UUID documentId);

  /**
   * Portable lexical search over extracted text, scoped by owner. In production this is replaced by
   * a PostgreSQL full-text GIN index (docs 12 §3); the JPQL form keeps the foundation testable
   * across databases.
   */
  @Query(
      """
            select p from DocumentPageEntity p, DocumentEntity d
             where p.documentId = d.id
               and d.ownerUserId = :owner
               and d.status <> com.foliomind.documents.domain.DocumentStatus.DELETED
               and lower(p.extractedText) like lower(concat('%', :q, '%'))
             order by d.updatedAt desc
            """)
  List<DocumentPageEntity> searchByText(@Param("owner") UUID owner, @Param("q") String q);

  /** PostgreSQL full-text search ranked by ts_rank. Native — runs only on Postgres (not H2). */
  @Query(
      value =
          """
            select d.id as document_id, p.page_number as page_number,
                   ts_rank(p.textsearch, plainto_tsquery('simple', :query)) as rank
            from document_page p
            join document d on d.id = p.document_id
            where d.owner_user_id = :owner
              and d.status <> 'DELETED'
              and p.textsearch @@ plainto_tsquery('simple', :query)
            order by rank desc
            """,
      nativeQuery = true)
  List<TextSearchHit> searchFullText(
      @Param("owner") UUID owner, @Param("query") String query, Pageable pageable);
}
