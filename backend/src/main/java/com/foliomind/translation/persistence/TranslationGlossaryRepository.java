package com.foliomind.translation.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TranslationGlossaryRepository
    extends JpaRepository<TranslationGlossaryEntity, UUID> {
  List<TranslationGlossaryEntity> findByOwnerIdAndSourceLanguageAndTargetLanguage(
      UUID ownerId, String sourceLanguage, String targetLanguage);
}
