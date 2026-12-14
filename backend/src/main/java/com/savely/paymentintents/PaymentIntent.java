package com.savely.paymentintents;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentIntent(
    UUID id, 
    BigDecimal amount, 
    String currency, 
    PaymentIntentStatus status, 
    Instant createdAt,
    UUID userId)
    {};