package com.savely.paymentintents;
import org.springframework.stereotype.Service;

import com.savely.users.UserNotFoundException;
import com.savely.users.UserRepository;

import java.util.*;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service 
public class PaymentIntentService {
    private final PaymentIntentRepository repository;
    private final UserRepository userRepository;

    public PaymentIntentService(PaymentIntentRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    } 

    public PaymentIntent create(CreatePaymentIntentRequest request, String idempotencyKey) {
        
        if (idempotencyKey != null && 
            (idempotencyKey.isBlank() || idempotencyKey.length() > 128)) {
                throw new InvalidIdempotencyKeyException();
            }
        
        if (!userRepository.existsById(request.userId())) {
            throw new UserNotFoundException();
        }

        PaymentIntentEntity entity = new PaymentIntentEntity(
            UUID.randomUUID(),
            request.amount().setScale(2, RoundingMode.UNNECESSARY),
            request.currency(),
            PaymentIntentStatus.CREATED,
            Instant.now().truncatedTo(ChronoUnit.MICROS),
            idempotencyKey,
            request.userId()
        );

        if (idempotencyKey == null) {
            return repository.save(entity).toResponse();
        }

        PaymentIntent candidate = entity.toResponse();

        repository.insertIfIdempotencyKeyAbsent(
            candidate.id(),
            candidate.amount(),
            candidate.currency(),
            candidate.status().name(),
            candidate.createdAt(),
            idempotencyKey,
            candidate.userId()
        );

        PaymentIntent stored = repository.findByIdempotencyKey(idempotencyKey)
            .orElseThrow(() -> new IllegalStateException(
                "Payment intent missing after idempotent insert"
            ))
            .toResponse();
        
        boolean sameAmount = 
            stored.amount().compareTo(request.amount()) == 0;
        
        boolean sameCurrency =
            stored.currency().equals(request.currency());
        
        boolean sameUser = Objects.equals(stored.userId(), request.userId());

        if ( !sameAmount || !sameCurrency || !sameUser) {
            throw new IdempotencyConflictException();
        }

        return stored;
    }

    public Optional<PaymentIntent> findById(UUID id) {
        return repository.findById(id)
                .map(PaymentIntentEntity::toResponse);
    }

}

    