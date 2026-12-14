package com.savely.auth;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.Id;

import java.util.UUID;
import java.time.Instant;

@Entity 
@Table(name = "user_credentials")
public class UserCredentialEntity {
    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, length = 254, updatable = true)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255, updatable = true)
    private String passwordHash;

    @Column(name = "created_at", nullable = false, updatable = false) 
    private Instant createdAt;

    protected UserCredentialEntity() {};

    public UserCredentialEntity(
        UUID userId,
        String email,
        String passwordHash,
        Instant createdAt
    ) {
        this.userId = userId;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public UUID getUserId() {
        return this.userId;
    }

    public String getEmail() {
        return this.email;
    }

    public String getPasswordHash() {
        return this.passwordHash;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }
}


