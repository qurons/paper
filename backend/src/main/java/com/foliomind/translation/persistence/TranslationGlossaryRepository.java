package com.foliomind.translation.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TranslationGlossaryRepository extends JpaRepository<TranslationGlossaryEntity, UUID> {
    List<TranslationGlossaryEntity> findByOwnerIdAndSourceLanguageAndTargetLanguage(
            UUID ownerId, String sourceLanguage, String targetLanguage);
}
