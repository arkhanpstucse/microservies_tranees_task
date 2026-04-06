package com.nbr.lpco.repository;

import com.nbr.lpco.entity.Application;
import com.nbr.lpco.entity.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

// CHANGED (Task 3): Added existsByApplicantNameAndProductNameAndStatusIn for duplicate check.
// CHANGED (Task 5): Added findByStatus for status filter endpoint.
// CHANGED (Task 9): Replaced applicantName query with applicant_id FK traversal (Applicant_Id).
// CHANGED (Task 11): Added countByStatus, findByCreatedAtAfter, findByProductNameContainingIgnoreCase.
// CHANGED (Task 12): Added Page<Application> findByStatus(status, pageable) for pagination.
@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    // Task 5: Simple status filter
    List<Application> findByStatus(ApplicationStatus status);

    // Task 9 (replaces Task 3's applicantName version): duplicate check using FK
    boolean existsByApplicant_IdAndProductNameAndStatusIn(
        Long applicantId, String productName, java.util.List<ApplicationStatus> statuses);

    // Task 11-A: Count by status
    long countByStatus(ApplicationStatus status);

    // Task 11-A: Find applications created after a given datetime
    List<Application> findByCreatedAtAfter(LocalDateTime dateTime);

    // Task 11-A: Keyword search on productName (case-insensitive)
    List<Application> findByProductNameContainingIgnoreCase(String keyword);

    // Task 12: Paginated status filter
    Page<Application> findByStatus(ApplicationStatus status, Pageable pageable);

    // Task 9 Bonus: Find by applicant email (navigates @ManyToOne join)
    List<Application> findByApplicant_Email(String email);
}
