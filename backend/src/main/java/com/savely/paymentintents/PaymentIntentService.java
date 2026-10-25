package com.savely.paymentintents;
import org.springframework.stereotype.Service;

import java.util.*;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service 
public class PaymentIntentService {
    private final PaymentIntentRepository repository;
    
    public PaymentIntentService(PaymentIntentRepository repository) {
        this.repository = repository;
    } 

    public PaymentIntent create(CreatePaymentIntentRequest request, String idempotencyKey) {
        if (idempotencyKey != null) {
            Optional<PaymentIntentEntity> existing = 
                repository.findByIdempotencyKey(idempotencyKey);       
            
            if (existing.isPresent()) {
                PaymentIntent previous = existing.get().toResponse();

                boolean sameAmount = 
                    previous.amount().compareTo(request.amount()) == 0;
            
                boolean sameCurrency = 
                    previous.currency().equals(request.currency());
                
                if (!sameAmount || !sameCurrency) {
                    throw new IdempotencyConflictException();
                }
                return previous;
            }
        }

        
        
        PaymentIntentEntity entity = new PaymentIntentEntity(
            UUID.randomUUID(),
            request.amount().setScale(2, RoundingMode.UNNECESSARY),
            request.currency(),
            PaymentIntentStatus.CREATED,
            Instant.now().truncatedTo(ChronoUnit.MICROS),
            idempotencyKey
        );

        return repository.save(entity).toResponse();
    }

    public Optional<PaymentIntent> findById(UUID id) {
        return repository.findById(id)
                .map(PaymentIntentEntity::toResponse);
    }

}

    