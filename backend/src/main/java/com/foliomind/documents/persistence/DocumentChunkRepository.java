package com.foliomind.documents.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunkEntity, UUID> {

    List<DocumentChunkEntity> findByDocumentIdIn(List<UUID> documentIds);

    void deleteByDocumentId(UUID documentId);
}
