package com.nbr.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

// NEW FILE (Task 11-B): Response DTO for the payment stats endpoint.
@Data
@AllArgsConstructor
public class PaymentStatsResponse {
    private Double totalCompleted;
}
