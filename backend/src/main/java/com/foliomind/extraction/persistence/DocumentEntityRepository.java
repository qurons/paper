package com.foliomind.extraction.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentEntityRepository extends JpaRepository<DocumentEntityRecord, UUID> {
  List<DocumentEntityRecord> findByDocumentId(UUID documentId);

  void deleteByDocumentId(UUID documentId);
}
