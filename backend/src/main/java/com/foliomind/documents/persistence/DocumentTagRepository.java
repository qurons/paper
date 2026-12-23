package com.foliomind.documents.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DocumentTagRepository extends JpaRepository<DocumentTagEntity, UUID> {

    List<DocumentTagEntity> findByDocumentId(UUID documentId);

    List<DocumentTagEntity> findByTagId(UUID tagId);

    boolean existsByDocumentIdAndTagId(UUID documentId, UUID tagId);

    void deleteByDocumentId(UUID documentId);

    void deleteByDocumentIdAndTagId(UUID documentId, UUID tagId);

    /** Resolve the tag linked to a document within the owner's scope (never another tenant's). */
    @Query("""
            select t from TagEntity t, DocumentTagEntity dt
             where dt.tagId = t.id
               and dt.documentId = :documentId
               and t.ownerUserId = :owner
            """)
    List<TagEntity> findTagsForDocument(@Param("documentId") UUID documentId, @Param("owner") UUID owner);
}
