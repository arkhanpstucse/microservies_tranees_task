package com.nbr.lpco.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// CHANGED (Task 1): Added @NotBlank / @Size validation on fields.
// CHANGED (Task 9): Replaced applicantName String with applicantId Long (FK to applicants table).
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationRequest {

    // CHANGED (Task 9): was "private String applicantName" — now references existing Applicant by ID
    @NotNull(message = "Applicant ID is required")
    private Long applicantId;

    @NotBlank(message = "Product name must not be blank")
    @Size(min = 2, max = 100, message = "Product name must be between 2 and 100 characters")
    private String productName;
}
