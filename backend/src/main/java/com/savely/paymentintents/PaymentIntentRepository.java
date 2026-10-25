package com.savely.paymentintents;

import java.util.UUID;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentIntentRepository
        extends JpaRepository<PaymentIntentEntity, UUID> {

        Optional<PaymentIntentEntity> findByIdempotencyKey(String idempotencyKey);
}