package com.nbr.oga.controller;

import com.nbr.oga.dto.ApprovalRequest;
import com.nbr.oga.dto.ReviewRequest;
import com.nbr.oga.entity.Review;
import com.nbr.oga.entity.ReviewStatus;
import com.nbr.oga.service.OgaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// CHANGED (Task 10): approveReview now accepts @Valid ApprovalRequest (enum + reviewerName + remarks).
// CHANGED (Task 11): getAllReviews accepts optional status and applicationId query params.
//                    applicationId support is required by Task 14 (LPCO summary calls GET /reviews?applicationId=).
@RestController
@RequestMapping("/api/reviews")
public class OgaController {

    private final OgaService ogaService;

    @Autowired
    public OgaController(OgaService ogaService) {
        this.ogaService = ogaService;
    }

    // Called by LPCO module
    @PostMapping
    public ResponseEntity<Review> createReview(@RequestBody ReviewRequest request) {
        return ResponseEntity.ok(ogaService.createReview(request));
    }

    // Task 11-C: optional status filter + optional applicationId filter (Task 14 uses applicationId)
    @GetMapping
    public ResponseEntity<List<Review>> getAllReviews(
            @RequestParam(required = false) ReviewStatus status,
            @RequestParam(required = false) Long applicationId) {
        if (applicationId != null) {
            // Task 14: return just the one review belonging to this application
            return ResponseEntity.ok(
                ogaService.getReviewByApplicationId(applicationId)
                    .map(List::of)
                    .orElse(List.of())
            );
        }
        return ResponseEntity.ok(ogaService.getAllReviews(status));
    }

    // Task 10: @Valid on ApprovalRequest, full DTO passed to service
    @PutMapping("/{id}/approve")
    public ResponseEntity<Review> approveReview(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalRequest request) {
        return ResponseEntity.ok(ogaService.approveReview(id, request));
    }
}
