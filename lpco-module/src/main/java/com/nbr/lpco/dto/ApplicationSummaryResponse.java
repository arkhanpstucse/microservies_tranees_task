package com.nbr.lpco.dto;

import com.nbr.lpco.entity.ApplicationStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// NEW FILE (Task 14): Aggregated cross-module summary response.
// payment and review sections are null when the downstream module is unreachable.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationSummaryResponse {

    private Long applicationId;
    private String applicantName;
    private String productName;
    private ApplicationStatus applicationStatus;
    private PaymentInfo payment;   // null if Payment module unreachable
    private ReviewInfo review;     // null if OGA module unreachable

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentInfo {
        private Long paymentId;
        private Double amount;
        private String paymentStatus;
        private String remarks;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewInfo {
        private Long reviewId;
        private String reviewStatus;
        private String reviewerName;
        private String remarks;
    }
}
