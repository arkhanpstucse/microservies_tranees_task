package com.nbr.lpco.entity;

// CHANGED (Task 5): Extracted from inner enum inside Application.java to a standalone file.
// Required because ApplicationStatus is now used across entity, service, controller, repository, and DTOs.
public enum ApplicationStatus {
    PENDING,
    PAID,
    APPROVED,
    REJECTED,
    CANCELLED   // ADDED (Task 13)
}
