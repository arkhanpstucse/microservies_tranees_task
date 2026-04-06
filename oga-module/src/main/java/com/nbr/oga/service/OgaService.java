package com.nbr.oga.service;

import com.nbr.oga.dto.ApprovalRequest;
import com.nbr.oga.dto.ReviewRequest;
import com.nbr.oga.entity.Review;
import com.nbr.oga.entity.ReviewStatus;
import com.nbr.oga.exception.EntityNotFoundException;
import com.nbr.oga.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// CHANGED (Task 2):  RuntimeException → EntityNotFoundException.
// CHANGED (Task 10): approveReview() now accepts full ApprovalRequest (enum status + reviewerName + remarks).
//                    Validates that PENDING is not set as target status (only APPROVED/REJECTED accepted).
// CHANGED (Task 11): getAllReviews(status) and getReviewByApplicationId(applicationId) added.
@Service
public class OgaService {

    private final ReviewRepository reviewRepository;
    private final RestTemplate restTemplate;
    private final String lpcoUrl;

    @Autowired
    public OgaService(ReviewRepository reviewRepository,
                      RestTemplate restTemplate,
                      @Value("${lpco.url}") String lpcoUrl) {
        this.reviewRepository = reviewRepository;
        this.restTemplate = restTemplate;
        this.lpcoUrl = lpcoUrl;
    }

    public Review createReview(ReviewRequest request) {
        Review review = new Review();
        review.setApplicationId(request.getApplicationId());
        review.setStatus(ReviewStatus.PENDING);
        return reviewRepository.save(review);
    }

    // Task 11-C: optional status filter
    public List<Review> getAllReviews(ReviewStatus status) {
        if (status != null) {
            return reviewRepository.findByStatus(status);
        }
        return reviewRepository.findAll();
    }

    // Task 11-C + Task 14
    public Optional<Review> getReviewByApplicationId(Long applicationId) {
        return reviewRepository.findByApplicationId(applicationId);
    }

    // Task 10: full ApprovalRequest — validates status, stores reviewerName + remarks
    public Review approveReview(Long id, ApprovalRequest request) {
        Review review = reviewRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Review", id));

        if (request.getStatus() == ReviewStatus.APPROVED) {
            review.setStatus(ReviewStatus.APPROVED);
        } else if (request.getStatus() == ReviewStatus.REJECTED) {
            review.setStatus(ReviewStatus.REJECTED);
        } else {
            // PENDING is not a valid target for this endpoint
            throw new IllegalStateException(
                "Cannot set review status to " + request.getStatus()
                + ". Only APPROVED or REJECTED are accepted.");
        }

        review.setReviewerName(request.getReviewerName());
        review.setRemarks(request.getRemarks());

        Review updated = reviewRepository.save(review);
        notifyLpcoModule(review.getApplicationId(), request.getStatus().name());
        return updated;
    }

    private void notifyLpcoModule(Long applicationId, String status) {
        try {
            String url = lpcoUrl + "/api/applications/" + applicationId + "/approved";
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("status", status);
            restTemplate.put(url, requestBody);
            System.out.println("Notified LPCO module for application: " + applicationId + " status: " + status);
        } catch (Exception e) {
            System.err.println("Failed to notify LPCO module: " + e.getMessage());
        }
    }
}
