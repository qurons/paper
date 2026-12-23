package com.foliomind.translation.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TranslationPageRepository extends JpaRepository<TranslationPageEntity, UUID> {
    List<TranslationPageEntity> findByTranslationJobIdOrderByPageNumberAsc(UUID jobId);
}
