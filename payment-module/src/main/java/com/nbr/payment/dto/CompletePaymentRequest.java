package com.nbr.payment.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// NEW FILE (Task 7): Optional body for PUT /api/payments/{id}/complete.
// remarks is optional (no @NotBlank) — null when body is omitted entirely.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompletePaymentRequest {

    @Size(max = 500, message = "Remarks must not exceed 500 characters")
    private String remarks;
}
