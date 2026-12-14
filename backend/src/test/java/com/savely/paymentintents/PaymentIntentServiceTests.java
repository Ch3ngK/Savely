package com.savely.paymentintents;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import com.savely.users.UserRepository;
import com.savely.users.UserNotFoundException;

import java.util.UUID;
import java.util.Optional;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class PaymentIntentServiceTests {
    private final PaymentIntentRepository repository = mock(PaymentIntentRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final PaymentIntentService paymentIntentService = new PaymentIntentService(repository, userRepository);
    
    @Test
    void create_savesIntentAndReturnsResponse() {
        when(repository.save(any(PaymentIntentEntity.class)))
            .thenAnswer(invocation ->
                invocation.getArgument(0, PaymentIntentEntity.class)
            );
        UUID userId = UUID.randomUUID();
        when(userRepository.existsById(userId)).thenReturn(true);
        
        CreatePaymentIntentRequest createPaymentIntentRequest = new CreatePaymentIntentRequest(new BigDecimal("20.00"), "SGD", userId);

        PaymentIntent intent = paymentIntentService.create(createPaymentIntentRequest, null);

        assertNotNull(intent.id());
        assertNotNull(intent.createdAt());
        assertEquals(new BigDecimal("20.00"), intent.amount());
        assertEquals("SGD", intent.currency());
        assertEquals(PaymentIntentStatus.CREATED, intent.status());
        
        assertEquals(userId, intent.userId());

        verify(repository).save(any(PaymentIntentEntity.class));
    }

    @Test
    void findById_unknownId_returnsEmpty() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());
    
        Optional<PaymentIntent> result = paymentIntentService.findById(id);

        assertTrue(result.isEmpty());
        verify(repository).findById(id);
    }

    @Test
    void findById_existingId_returnsResponse() {
        UUID id = UUID.randomUUID();
        
        PaymentIntentEntity entity = new PaymentIntentEntity(
            id,
            new BigDecimal("20.00"),
            "SGD",
            PaymentIntentStatus.CREATED,
            Instant.parse("2026-10-25T00:00:00Z"),
            null,
            null
        );

        when (repository.findById(id))
            .thenReturn(Optional.of(entity));
        
        PaymentIntent result =
            paymentIntentService.findById(id).orElseThrow();

        assertEquals(entity.toResponse(), result);
        verify(repository).findById(id);
    }

    @Test
    void create_sameKeyAndRequest_returnsExistingIntent() {
        String key = "retry-test-001";
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        PaymentIntentEntity existing = new PaymentIntentEntity(
            id,
            new BigDecimal("20.00"),
            "SGD",
            PaymentIntentStatus.CREATED,
            Instant.parse("2026-10-25T00:00:00Z"),
            key,
            userId
        );

        when(repository.findByIdempotencyKey(key))
            .thenReturn(Optional.of(existing));
        
        when(userRepository.existsById(userId))
            .thenReturn(true);
        
        CreatePaymentIntentRequest request = new CreatePaymentIntentRequest(new BigDecimal("20.00"), "SGD", userId);

        PaymentIntent intent = paymentIntentService.create(request, key);

        assertEquals(existing.toResponse(), intent);
        verify(repository).findByIdempotencyKey(key);
        verify(repository, never()).save(any(PaymentIntentEntity.class));
    }

    @Test
    void create_sameKeyButDifferentAmount_throwsConflict () {
        String key = "retry-test-002";
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        PaymentIntentEntity entity = new PaymentIntentEntity(
            id,
            new BigDecimal("20.00"),
            "SGD",
            PaymentIntentStatus.CREATED,
            Instant.parse("2026-10-25T00:00:00Z"),
            key,
            userId
        );

        when (repository.findByIdempotencyKey(key))
            .thenReturn(Optional.of(entity));

        when(userRepository.existsById(userId))
            .thenReturn(true);

        CreatePaymentIntentRequest request = new CreatePaymentIntentRequest(new BigDecimal("30.00"), "SGD", userId);

        assertThrows(
            IdempotencyConflictException.class,
            () -> paymentIntentService.create(request, key)
        );
        verify(repository).findByIdempotencyKey(key);
        verify(repository, never()).save(any(PaymentIntentEntity.class));
    }
    @Test
    void create_unknownUser_throwsBeforeAccessingPayments() {
        UUID userId = UUID.randomUUID();
        when(userRepository.existsById(userId)).thenReturn(false);
        CreatePaymentIntentRequest request =
            new CreatePaymentIntentRequest(new BigDecimal("20.00"), "SGD", userId);

        assertThrows(UserNotFoundException.class,
            () -> paymentIntentService.create(request, "unknown-user"));
        verifyNoInteractions(repository);
    }

    @Test
    void create_sameKeyButDifferentUser_throwsConflict() {
        UUID originalUserId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        String key = "different-owner";
        PaymentIntentEntity existing = new PaymentIntentEntity(
            UUID.randomUUID(), new BigDecimal("20.00"), "SGD",
            PaymentIntentStatus.CREATED, Instant.parse("2026-10-25T00:00:00Z"),
            key, originalUserId
        );
        when(userRepository.existsById(otherUserId)).thenReturn(true);
        when(repository.findByIdempotencyKey(key)).thenReturn(Optional.of(existing));
        CreatePaymentIntentRequest request =
            new CreatePaymentIntentRequest(new BigDecimal("20.00"), "SGD", otherUserId);

        assertThrows(IdempotencyConflictException.class,
            () -> paymentIntentService.create(request, key));
        assertEquals(originalUserId, existing.getUserId());
    }
}
