package com.savely.auth;

import com.savely.users.UserRepository;
import com.savely.users.UserResponse;
import com.savely.users.UserEntity;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
public class RegistrationServiceTests {
    @Autowired
    RegistrationService registrationService;

    @Autowired
    UserRepository userRepository;

    @Autowired
    UserCredentialRepository userCredentialRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void register_validRequest_persistsUserAndCredentials() {
        UUID id = UUID.randomUUID();
        String email = "SAMUEL-" + id + "@example.com";
        String rawPassword = "samuel123";
        RegisterRequest request = new RegisterRequest("Samuel", email, rawPassword);
        UserResponse response = registrationService.register(request);
        
        UserEntity savedUserEntity = userRepository.findById(response.id()).orElseThrow();
        UserCredentialEntity savedCredentialEntity = userCredentialRepository.findById(response.id()).orElseThrow();
        String storedHash = savedCredentialEntity.getPasswordHash();

        assertEquals(response.id(), savedUserEntity.getId());
        assertEquals(response.id(), savedCredentialEntity.getUserId());
        assertEquals("Samuel", savedUserEntity.getDisplayName());
        assertEquals(email.toLowerCase(Locale.ROOT), savedCredentialEntity.getEmail());
        assertNotEquals(rawPassword, storedHash);
        assertTrue(passwordEncoder.matches(rawPassword, storedHash));
    }

    @Test 
    void register_existingEmail_throwsEmailAlreadyRegistered() {
        UUID id = UUID.randomUUID();
        String email = "SAMUEL-" + id + "@example.com";
        String email2 = "Samuel-" + id + "@example.com";
        String rawPassword = "samuel123";
        RegisterRequest request = new RegisterRequest("Samuel", email, rawPassword);
        RegisterRequest request2 = new RegisterRequest("Samuel", email2, rawPassword);

        UserResponse response = registrationService.register(request);

        UserEntity savedUserEntity = userRepository.findById(response.id()).orElseThrow();
        UserCredentialEntity savedCredentialEntity = userCredentialRepository.findById(response.id()).orElseThrow();
        String storedHash = savedCredentialEntity.getPasswordHash();

        assertThrows(EmailAlreadyRegisteredException.class, 
                        () -> registrationService.register(request2)
        );
        assertEquals(response.id(), savedUserEntity.getId());
        assertEquals(response.id(), savedCredentialEntity.getUserId());
        assertEquals("Samuel", savedUserEntity.getDisplayName());
        assertEquals(email.toLowerCase(Locale.ROOT), savedCredentialEntity.getEmail());
        assertNotEquals(rawPassword, storedHash);
        assertTrue(passwordEncoder.matches(rawPassword, storedHash));
    }
}
