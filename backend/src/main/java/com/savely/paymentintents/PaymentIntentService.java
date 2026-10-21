package com.savely.paymentintents;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.*;
import java.time.Instant;

@Service 
public class PaymentIntentService {
    private final Map<UUID, PaymentIntent> paymentIntents = new ConcurrentHashMap<>();

    public PaymentIntent create(CreatePaymentIntentRequest request) {
        PaymentIntent intent = new PaymentIntent(
            UUID.randomUUID(),
            request.amount(),
            request.currency(),
            PaymentIntentStatus.CREATED,
            Instant.now()
        );

        paymentIntents.put(intent.id(), intent);

        return intent;
    }

    public Optional<PaymentIntent> findById(UUID id) {
        return Optional.ofNullable(paymentIntents.get(id));
    }

}

    