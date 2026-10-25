package com.savely.common.error;

import java.time.Instant;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.savely.paymentintents.IdempotencyConflictException;

@RestControllerAdvice 
public class GlobalExceptionHandler {
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
        MethodArgumentNotValidException exception, 
        HttpServletRequest request
    ) {
        ApiError error = new ApiError(
            Instant.now(),
            400,
            "VALIDATION_FAILED",
            "Request validation failed",
            request.getRequestURI()
        );
        
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<ApiError> handleIdempotencyConflict(
        IdempotencyConflictException exception,
        HttpServletRequest request
    ) {
        ApiError error = new ApiError(
            Instant.now(),
            409,
            "IDEMPOTENCY_CONFLICT",
            exception.getMessage(),
            request.getRequestURI()
    );

    return ResponseEntity.status(409).body(error);
}
}

