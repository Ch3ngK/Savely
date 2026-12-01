package com.savely.users;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.Id;

import java.util.UUID;
import java.time.Instant;


@Entity
@Table(name = "users") 
public class UserEntity {
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "display_name", length = 100, 
            nullable = false)
    private String displayName;

    @Column(name = "created_at", nullable = false, 
            updatable = false)
    private Instant createdAt;

    protected UserEntity() {}

    public UserEntity(
        UUID id,
        String displayName,
        Instant createdAt) {
        this.id = id;
        this.displayName = displayName;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return this.id;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }
    
}
