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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Callable;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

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

    @Autowired
    JdbcTemplate jdbcTemplate;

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

    @Test
    void register_concurrentSameEmail_createsOnlyOneAccount() throws Exception {
        UUID id = UUID.randomUUID();
        String email = "ADAM-" + id + "@example.com";
        String displayName = "Adam-" + id;
        String rawPassword = "adam123";
        ExecutorService executor = Executors.newFixedThreadPool(2);
        
        RegisterRequest request = new RegisterRequest(displayName, email, rawPassword);
        
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

            Callable<Boolean> task = () -> {
        ready.countDown();

        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Start signal timed out");
        }

        try {
            registrationService.register(request);
            return true;
        } catch (EmailAlreadyRegisteredException exception) {
            return false;
        }
    };

    try {
        Future<Boolean> first = executor.submit(task);
        Future<Boolean> second = executor.submit(task);

        assertTrue(
            ready.await(5, TimeUnit.SECONDS),
            "Both workers should become ready"
        );

        start.countDown();

        boolean firstSucceeded = first.get(15, TimeUnit.SECONDS);
        boolean secondSucceeded = second.get(15, TimeUnit.SECONDS);

        assertNotEquals(
            firstSucceeded,
            secondSucceeded,
            "Exactly one registration should succeed"
        );

        Long credentialCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM user_credentials WHERE lower(email) = ?",
            Long.class,
            email.toLowerCase(Locale.ROOT)
        );

        Long userCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM users WHERE display_name = ?",
            Long.class,
            displayName
        );

        assertEquals(1L, credentialCount.longValue());
        assertEquals(1L, userCount.longValue());

        UserCredentialEntity credentials = userCredentialRepository
            .findByEmailIgnoreCase(email)
            .orElseThrow();

        UserEntity user = userRepository
            .findById(credentials.getUserId())
            .orElseThrow();

        assertEquals(displayName, user.getDisplayName());
    } finally {
        start.countDown();
        executor.shutdownNow();

        assertTrue(
            executor.awaitTermination(5, TimeUnit.SECONDS),
            "Worker threads should stop"
        );
    }
        
    }
}
