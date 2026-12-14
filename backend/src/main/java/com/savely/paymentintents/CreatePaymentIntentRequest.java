package com.savely.paymentintents;
import java.util.UUID;
import java.math.BigDecimal;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreatePaymentIntentRequest(
    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 12, fraction = 2) 
    BigDecimal amount, 
    
    @NotBlank
    @Pattern(regexp = "SGD")
    String currency,

    @NotNull
    UUID userId
    ) {
}
