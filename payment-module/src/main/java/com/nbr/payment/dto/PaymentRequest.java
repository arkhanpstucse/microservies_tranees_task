package com.nbr.payment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// CHANGED (Task 1): Added @NotNull on applicationId, @Positive on amount.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {

    @NotNull(message = "Application ID must not be null")
    private Long applicationId;

    @Positive(message = "Amount must be greater than zero")
    private Double amount;
}
