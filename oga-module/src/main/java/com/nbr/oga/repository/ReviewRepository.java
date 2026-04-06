package com.nbr.oga.repository;

import com.nbr.oga.entity.Review;
import com.nbr.oga.entity.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// CHANGED (Task 11-C): Added findByStatus and findByApplicationId methods.
// findByApplicationId is required by Task 14 summary endpoint (LPCO calls GET /api/reviews?applicationId=).
@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    // Task 11-C: Filter reviews by status
    List<Review> findByStatus(ReviewStatus status);

    // Task 11-C + Task 14: Find the single review for a given application
    Optional<Review> findByApplicationId(Long applicationId);
}
