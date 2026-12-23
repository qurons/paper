package com.foliomind.translation.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DerivedDocumentRepository extends JpaRepository<DerivedDocumentEntity, UUID> {
  List<DerivedDocumentEntity> findByTranslationJobId(UUID jobId);
}
