package com.foliomind.translation.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TranslationJobRepository extends JpaRepository<TranslationJobEntity, UUID> {
    Optional<TranslationJobEntity> findByIdAndOwnerId(UUID id, UUID ownerId);
}
