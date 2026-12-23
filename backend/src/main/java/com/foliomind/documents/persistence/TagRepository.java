package com.foliomind.documents.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagRepository extends JpaRepository<TagEntity, UUID> {
  List<TagEntity> findByOwnerUserId(UUID ownerUserId);

  Optional<TagEntity> findByOwnerUserIdAndNameIgnoreCase(UUID ownerUserId, String name);

  Optional<TagEntity> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);
}
