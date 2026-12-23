package com.foliomind.documents.persistence;

import com.foliomind.search.VectorHit;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunkEntity, UUID> {

  List<DocumentChunkEntity> findByDocumentIdIn(List<UUID> documentIds);

  List<DocumentChunkEntity> findByDocumentId(UUID documentId);

  void deleteByDocumentId(UUID documentId);

  /** Persist a pgvector embedding (native — Postgres only). */
  @Modifying
  @Query(
      value =
          "update document_chunk set embedding = cast(:vec as vector) where id = cast(:id as uuid)",
      nativeQuery = true)
  int setEmbedding(@Param("id") UUID id, @Param("vec") String vec);

  /** Nearest chunks by cosine distance (native — Postgres + pgvector only). */
  @Query(
      value =
          """
            select c.id as id, c.document_id as document_id, c.page_number as page_number,
                   c.content as content, (c.embedding <=> cast(:vec as vector)) as distance
            from document_chunk c
            join document d on d.id = c.document_id
            where d.owner_user_id = :owner
              and c.embedding is not null
            order by c.embedding <=> cast(:vec as vector)
            limit :limit
            """,
      nativeQuery = true)
  List<VectorHit> findNearest(
      @Param("owner") UUID owner, @Param("vec") String vec, @Param("limit") int limit);
}
