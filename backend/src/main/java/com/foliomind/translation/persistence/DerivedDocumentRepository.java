package com.foliomind.translation.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DerivedDocumentRepository extends JpaRepository<DerivedDocumentEntity, UUID> {
    List<DerivedDocumentEntity> findByTranslationJobId(UUID jobId);
}
