package com.foliomind.identity.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUserEntity, UUID> {

  Optional<AppUserEntity> findByIdentitySubject(String identitySubject);
}
