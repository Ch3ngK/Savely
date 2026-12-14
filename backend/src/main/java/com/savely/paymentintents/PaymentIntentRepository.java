package com.savely.paymentintents;

import java.util.UUID;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;


public interface PaymentIntentRepository
        extends JpaRepository<PaymentIntentEntity, UUID> {

        Optional<PaymentIntentEntity> findByIdempotencyKey(String idempotencyKey);

        @Modifying // Identifies a query that changes data.
        @Transactional // Runs this operation within a transaction.
        @Query(value = """
                INSERT INTO payment_intents (
                        id, amount, currency, status, created_at, idempotency_key, user_id
                )
                VALUES (
                        :id, :amount, :currency, :status, :createdAt, :idempotencyKey, :userId
                )
                ON CONFLICT ON CONSTRAINT uq_payment_intents_idempotency_key
                DO NOTHING
                """, nativeQuery = true)
        int insertIfIdempotencyKeyAbsent(
                @Param("id") UUID id,
                @Param("amount") BigDecimal amount,
                @Param("currency") String currency,
                @Param("status") String status,
                @Param("createdAt") Instant createdAt,
                @Param("idempotencyKey") String idempotencyKey,
                @Param("userId") UUID userId
        );

}