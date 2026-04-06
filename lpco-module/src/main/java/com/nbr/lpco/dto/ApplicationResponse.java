package com.nbr.lpco.dto;

import com.nbr.lpco.entity.ApplicationStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// NEW FILE (Task 9): Response DTO that decouples the API contract from the JPA entity.
// Avoids LazyInitializationException caused by serialising the lazy-loaded @ManyToOne Applicant.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationResponse {
    private Long id;
    private Long applicantId;
    private String applicantName;    // eagerly read inside service while JPA session is open
    private String applicantEmail;
    private String productName;
    private ApplicationStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
