package com.savely.users;

import java.time.Instant;
import java.util.UUID;

public record UserResponse( 
    UUID id,
    String displayName, 
    Instant createdAt) {};
