package com.savely.paymentintents;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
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
    private final PaymentIntentService paymentIntentService = new PaymentIntentService(repository);
    @Test
    void create_savesIntentAndReturnsResponse() {
        when(repository.save(any(PaymentIntentEntity.class)))
            .thenAnswer(invocation ->
                invocation.getArgument(0, PaymentIntentEntity.class)
            );
        
        CreatePaymentIntentRequest createPaymentIntentRequest = new CreatePaymentIntentRequest(new BigDecimal("20.00"), "SGD");

        PaymentIntent intent = paymentIntentService.create(createPaymentIntentRequest, null);

        assertNotNull(intent.id());
        assertNotNull(intent.createdAt());
        assertEquals(new BigDecimal("20.00"), intent.amount());
        assertEquals("SGD", intent.currency());
        assertEquals(PaymentIntentStatus.CREATED, intent.status());
    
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

        PaymentIntentEntity existing = new PaymentIntentEntity(
            id,
            new BigDecimal("20.00"),
            "SGD",
            PaymentIntentStatus.CREATED,
            Instant.parse("2026-10-25T00:00:00Z"),
            key
        );

        when(repository.findByIdempotencyKey(key))
            .thenReturn(Optional.of(existing));
        
        CreatePaymentIntentRequest request = new CreatePaymentIntentRequest(new BigDecimal("20.00"), "SGD");

        PaymentIntent intent = paymentIntentService.create(request, key);

        assertEquals(existing.toResponse(), intent);
        verify(repository).findByIdempotencyKey(key);
        verify(repository, never()).save(any(PaymentIntentEntity.class));
    }

    @Test
    void create_sameKeyButDifferentAmount_throwsConflict () {
        String key = "retry-test-002";
        UUID id = UUID.randomUUID();

        PaymentIntentEntity entity = new PaymentIntentEntity(
            id,
            new BigDecimal("20.00"),
            "SGD",
            PaymentIntentStatus.CREATED,
            Instant.parse("2026-10-25T00:00:00Z"),
            key
        );

        when (repository.findByIdempotencyKey(key))
            .thenReturn(Optional.of(entity));

        CreatePaymentIntentRequest request = new CreatePaymentIntentRequest(new BigDecimal("30.00"), "SGD");

        assertThrows(
            IdempotencyConflictException.class,
            () -> paymentIntentService.create(request, key)
        );
        verify(repository).findByIdempotencyKey(key);
        verify(repository, never()).save(any(PaymentIntentEntity.class));
    }
}
