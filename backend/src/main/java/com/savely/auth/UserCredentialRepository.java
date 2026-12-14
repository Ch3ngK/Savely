package com.savely.auth;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.Optional;

public interface UserCredentialRepository extends JpaRepository<UserCredentialEntity, UUID> {
    public Optional<UserCredentialEntity> findByEmailIgnoreCase(String email);
}
