package com.foliomind.translation.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TranslationPageRepository extends JpaRepository<TranslationPageEntity, UUID> {
  List<TranslationPageEntity> findByTranslationJobIdOrderByPageNumberAsc(UUID jobId);
}
