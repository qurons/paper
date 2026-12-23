package com.foliomind.extraction.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentEntityRepository extends JpaRepository<DocumentEntityRecord, UUID> {
    List<DocumentEntityRecord> findByDocumentId(UUID documentId);

    void deleteByDocumentId(UUID documentId);
}
