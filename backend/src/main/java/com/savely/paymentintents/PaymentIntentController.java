package com.savely.paymentintents;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import jakarta.validation.Valid;

@RestController 
@RequestMapping("/api/payment-intents")
public class PaymentIntentController {
    private final PaymentIntentService paymentIntentService;
    
    public PaymentIntentController(PaymentIntentService paymentIntentService) {
        this.paymentIntentService = paymentIntentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentIntent create(
        @Valid
        @RequestBody
        CreatePaymentIntentRequest request,
        @RequestHeader(value = "Idempotency-Key", required = false)
        String idempotencyKey
    ) {
        return paymentIntentService.create(request, idempotencyKey);
    }

    @GetMapping("/{id}") 
    public ResponseEntity<PaymentIntent> findById(@PathVariable("id") UUID id) {
        return ResponseEntity.of(paymentIntentService.findById(id));
    }
}
