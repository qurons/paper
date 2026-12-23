package com.foliomind.translation.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TranslationJobRepository extends JpaRepository<TranslationJobEntity, UUID> {
  Optional<TranslationJobEntity> findByIdAndOwnerId(UUID id, UUID ownerId);
}
