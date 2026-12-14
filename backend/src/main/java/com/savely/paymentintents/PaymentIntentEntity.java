package com.savely.paymentintents;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity 
@Table(name = "payment_intents")
public class PaymentIntentEntity {
    @Id 
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PaymentIntentStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "idempotency_key", length = 128, updatable = false)
    private String idempotencyKey;

    @Column(name = "user_id", nullable = true, updatable = false)
    private UUID userId;

    protected PaymentIntentEntity() {
    }

    public PaymentIntentEntity(
        UUID id,
        BigDecimal amount,
        String currency,
        PaymentIntentStatus status,
        Instant createdAt,
        String idempotencyKey,
        UUID userId
    ) {
        this.id = id;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.createdAt = createdAt;
        this.idempotencyKey = idempotencyKey;
        this.userId = userId;
    }

    public PaymentIntent toResponse() {
        return new PaymentIntent(id, amount, currency, status, createdAt, userId);
    }

    public UUID getUserId() {
        return this.userId;
    }
}
