package com.savely.common.error;

import java.time.Instant;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.savely.paymentintents.IdempotencyConflictException;
import com.savely.paymentintents.InvalidIdempotencyKeyException;
import com.savely.users.UserNotFoundException;
import com.savely.auth.EmailAlreadyRegisteredException;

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

    @ExceptionHandler(InvalidIdempotencyKeyException.class)
    public ResponseEntity<ApiError> handleInvalidIdempotencyKey(
        InvalidIdempotencyKeyException exception,
        HttpServletRequest request
    ) {
        ApiError error = new ApiError(
            Instant.now(),
            400,
            "INVALID_IDEMPOTENCY_KEY",
            exception.getMessage(),
            request.getRequestURI()
        );

        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiError> handleUserNotFound(
        UserNotFoundException exception,
        HttpServletRequest request
    ) {
        ApiError error = new ApiError(
            Instant.now(),
            404,
            "USER_NOT_FOUND",
            "User was not found",
            request.getRequestURI()
        );

        return ResponseEntity.status(404).body(error);
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ResponseEntity<ApiError> handleDuplicateEmail(
        EmailAlreadyRegisteredException exception,
        HttpServletRequest request
    ) {
        ApiError error = new ApiError(
            Instant.now(),
            409,
            "EMAIL_ALREADY_REGISTERED",
            "Email is already registered.",
            request.getRequestURI()
        );

        return ResponseEntity.status(409).body(error);
    }
    
}

