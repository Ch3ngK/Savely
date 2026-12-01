package com.savely.users;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class UserService {
    private final UserRepository repository;
    
    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public UserResponse create(CreateUserRequest request) {
        UserEntity entity = new UserEntity(
            UUID.randomUUID(),
            request.displayName(),
            Instant.now().truncatedTo(ChronoUnit.MICROS)
        );

        UserEntity stored = repository.save(entity);
        
        return new UserResponse(
            stored.getId(),
            stored.getDisplayName(),
            stored.getCreatedAt()
        );
    }

}
