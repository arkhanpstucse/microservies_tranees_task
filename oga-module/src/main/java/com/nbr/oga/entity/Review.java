package com.nbr.oga.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// CHANGED (Task 4):  Added createdAt / updatedAt audit timestamps.
// CHANGED (Task 10): Added reviewerName and remarks columns.
//                    Removed inner ReviewStatus enum — now standalone in ReviewStatus.java.
@Entity
@Table(name = "reviews")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReviewStatus status;

    // NEW (Task 10): Who performed the review
    @Column(name = "reviewer_name", length = 100)
    private String reviewerName;

    // NEW (Task 10): Optional review remarks
    @Column(length = 500)
    private String remarks;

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
