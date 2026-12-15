package com.savely.auth;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.savely.users.UserRepository;
import com.savely.users.UserResponse;
import com.savely.users.UserEntity;

import jakarta.transaction.Transactional;

import org.springframework.dao.DataIntegrityViolationException;

@Service
public class RegistrationService {
    
    private final UserRepository userRepository;
    private final UserCredentialRepository userCredentialRepository;
    private final PasswordEncoder passwordEncoder;
    
    public RegistrationService(
        UserRepository userRepository,
        UserCredentialRepository userCredentialRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.userCredentialRepository = userCredentialRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (
        userCredentialRepository.findByEmailIgnoreCase(email).isPresent()) {
           throw new EmailAlreadyRegisteredException();
        }
        
        UUID id = UUID.randomUUID();
        Instant timestamp = Instant.now().truncatedTo(ChronoUnit.MICROS);
        String hashedPassword = passwordEncoder.encode(request.password());

        UserEntity userEntity = new UserEntity(id, request.displayName(), timestamp);
        UserCredentialEntity userCredentialEntity = new UserCredentialEntity(id, email, hashedPassword, timestamp);
        
        userRepository.save(userEntity);
        try {
            userCredentialRepository.saveAndFlush(userCredentialEntity);
        } catch (DataIntegrityViolationException exception) {
            Throwable cause = exception;

            // "uq_user_credentials_email_lower" refers to the unique index name created in V5 migration.
            while (cause != null) {
                if (cause instanceof org.hibernate.exception.ConstraintViolationException violation 
                    &&
                    "uq_user_credentials_email_lower".equals(violation.getConstraintName())) {
                        throw new EmailAlreadyRegisteredException();
                    }

                    cause = cause.getCause();
            }
            throw exception;
        }
        
        return new UserResponse(id, request.displayName(), timestamp);
    }
}
