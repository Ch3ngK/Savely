package com.savely.paymentintents;

public class InvalidIdempotencyKeyException extends RuntimeException {
    
    public InvalidIdempotencyKeyException() {
        super("Idempotency-Key must be non-blank and at most 128 characters");
    }
}
