package com.savely.paymentintents;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class PaymentIntentServiceTests {
    
    @Test
    void create_storesIntentForRetrieval() {
        PaymentIntentService paymentIntentService = new PaymentIntentService();
        CreatePaymentIntentRequest createPaymentIntentRequest = new CreatePaymentIntentRequest(new BigDecimal("20.00"), "SGD");

        PaymentIntent intent = paymentIntentService.create(createPaymentIntentRequest);
        PaymentIntent retrieved = paymentIntentService.findById(intent.id()).orElseThrow();

        assertNotNull(intent.id());
        assertEquals(intent, retrieved); 
        assertNotNull(intent.createdAt());
        assertEquals(new BigDecimal("20.00"), intent.amount());
        assertEquals(intent.currency(), "SGD");
        assertEquals(intent.status(), PaymentIntentStatus.CREATED);
    }

    @Test
    void findById_unknownId_returnsEmpty() {
        PaymentIntentService paymentIntentService = new PaymentIntentService();
        Optional<PaymentIntent> result = paymentIntentService.findById(UUID.randomUUID());

        assertTrue(result.isEmpty());
    }
}
