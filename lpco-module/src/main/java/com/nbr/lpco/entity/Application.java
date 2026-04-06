package com.nbr.lpco.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// CHANGED (Task 4): Added createdAt / updatedAt with @PrePersist / @PreUpdate hooks.
// CHANGED (Task 5): Removed inner ApplicationStatus enum — now standalone in ApplicationStatus.java.
//                   Added @Enumerated column with columnDefinition for DB-level check.
// CHANGED (Task 9): Removed applicantName String column; replaced with @ManyToOne Applicant join.
@Entity
@Table(name = "applications")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // CHANGED (Task 9): was "private String applicantName" — replaced with FK join to applicants table
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicant_id", nullable = false)
    private Applicant applicant;

    @Column(name = "product_name", nullable = false)
    private String productName;

    // CHANGED (Task 5): columnDefinition adds DB-level CHECK constraint
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(20) CHECK (status IN ('PENDING','PAID','APPROVED','REJECTED','CANCELLED'))")
    private ApplicationStatus status;

    // NEW (Task 4): Audit timestamps
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
