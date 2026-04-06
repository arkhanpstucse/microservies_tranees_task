package com.nbr.lpco.service;

import com.nbr.lpco.dto.*;
import com.nbr.lpco.entity.Applicant;
import com.nbr.lpco.entity.Application;
import com.nbr.lpco.entity.ApplicationStatus;
import com.nbr.lpco.exception.EntityNotFoundException;
import com.nbr.lpco.repository.ApplicantRepository;
import com.nbr.lpco.repository.ApplicationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// CHANGED (Task 2):  RuntimeException replaced with EntityNotFoundException throughout.
// CHANGED (Task 3):  Duplicate-check added in createApplication().
// CHANGED (Task 3.5):updateApplication() PATCH method added.
// CHANGED (Task 5):  getAllApplications(status,pageable), updateToApproved() now uses ApplicationStatus enum.
// CHANGED (Task 9):  createApplication() looks up Applicant by ID; toResponse() helper added;
//                    all return types changed Application -> ApplicationResponse.
//                    ApplicantRepository injected.
// CHANGED (Task 11): searchByKeyword() added.
// CHANGED (Task 12): getAllApplications() accepts Pageable, returns Page<ApplicationResponse>.
// CHANGED (Task 13): cancelApplication() added.
// CHANGED (Task 14): getApplicationSummary(), fetchPaymentInfo(), fetchReviewInfo() added.
@Service
public class LpcoService {

    private final ApplicationRepository applicationRepository;
    private final ApplicantRepository applicantRepository;
    private final RestTemplate restTemplate;
    private final String paymentUrl;
    private final String ogaUrl;

    @Autowired
    public LpcoService(ApplicationRepository applicationRepository,
                       ApplicantRepository applicantRepository,
                       RestTemplate restTemplate,
                       @Value("${payment.url}") String paymentUrl,
                       @Value("${oga.url}") String ogaUrl) {
        this.applicationRepository = applicationRepository;
        this.applicantRepository = applicantRepository;
        this.restTemplate = restTemplate;
        this.paymentUrl = paymentUrl;
        this.ogaUrl = ogaUrl;
    }

    // ─────────────────────────────────────────────────────────
    // Task 9: private mapper — keeps JPA session open while reading lazy fields
    // ─────────────────────────────────────────────────────────
    private ApplicationResponse toResponse(Application app) {
        ApplicationResponse r = new ApplicationResponse();
        r.setId(app.getId());
        r.setApplicantId(app.getApplicant().getId());
        r.setApplicantName(app.getApplicant().getName());
        r.setApplicantEmail(app.getApplicant().getEmail());
        r.setProductName(app.getProductName());
        r.setStatus(app.getStatus());
        r.setCreatedAt(app.getCreatedAt());
        r.setUpdatedAt(app.getUpdatedAt());
        return r;
    }

    // ─────────────────────────────────────────────────────────
    // Task 9 (+ Task 3 duplicate check migrated from applicantName → applicantId)
    // ─────────────────────────────────────────────────────────
    public ApplicationResponse createApplication(ApplicationRequest request) {
        // Task 3 (migrated Task 9): duplicate check via FK
        boolean duplicate = applicationRepository.existsByApplicant_IdAndProductNameAndStatusIn(
            request.getApplicantId(), request.getProductName(),
            List.of(ApplicationStatus.PENDING, ApplicationStatus.PAID));
        if (duplicate) {
            throw new IllegalStateException(
                "An active application already exists for applicant ID "
                + request.getApplicantId() + " with product '" + request.getProductName() + "'");
        }

        Applicant applicant = applicantRepository.findById(request.getApplicantId())
            .orElseThrow(() -> new EntityNotFoundException("Applicant", request.getApplicantId()));

        Application application = new Application();
        application.setApplicant(applicant);
        application.setProductName(request.getProductName());
        application.setStatus(ApplicationStatus.PENDING);

        Application saved = applicationRepository.save(application);
        createPaymentInPaymentModule(saved.getId());
        return toResponse(saved);
    }

    // Task 9
    public ApplicationResponse getApplication(Long id) {
        return toResponse(applicationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Application", id)));
    }

    // Tasks 5 + 12: paginated + optional status filter
    public Page<ApplicationResponse> getAllApplications(ApplicationStatus status, Pageable pageable) {
        Page<Application> page = (status != null)
            ? applicationRepository.findByStatus(status, pageable)
            : applicationRepository.findAll(pageable);
        return page.map(this::toResponse);
    }

    // Task 11-A: keyword search on productName
    public List<ApplicationResponse> searchByKeyword(String keyword) {
        return applicationRepository.findByProductNameContainingIgnoreCase(keyword)
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    // Task 9 Bonus: filter by applicant email
    public List<ApplicationResponse> getByApplicantEmail(String email) {
        return applicationRepository.findByApplicant_Email(email)
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    // Task 3.5: PATCH — only while PENDING
    public ApplicationResponse updateApplication(Long id, ApplicationUpdateRequest request) {
        Application application = applicationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Application", id));
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new IllegalStateException(
                "Application can only be updated while PENDING. Current status: "
                + application.getStatus());
        }
        application.setProductName(request.getProductName());
        return toResponse(applicationRepository.save(application));
    }

    // Task 9 (called by Payment module)
    public ApplicationResponse updateToPaid(Long id) {
        Application application = applicationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Application", id));
        application.setStatus(ApplicationStatus.PAID);
        Application updated = applicationRepository.save(application);
        createReviewInOgaModule(id);
        return toResponse(updated);
    }

    // Task 5 + Task 9: uses ApplicationStatus enum instead of raw String
    public ApplicationResponse updateToApproved(Long id, ApplicationStatus status) {
        Application application = applicationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Application", id));
        application.setStatus(status);
        return toResponse(applicationRepository.save(application));
    }

    // Task 13: cancel — only while PENDING
    public ApplicationResponse cancelApplication(Long id) {
        Application application = applicationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Application", id));
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new IllegalStateException(
                "Cannot cancel an application in status '"
                + application.getStatus()
                + "'. Only PENDING applications can be cancelled.");
        }
        application.setStatus(ApplicationStatus.CANCELLED);
        return toResponse(applicationRepository.save(application));
    }

    // ─────────────────────────────────────────────────────────
    // Task 14: cross-module summary
    // ─────────────────────────────────────────────────────────
    public ApplicationSummaryResponse getApplicationSummary(Long id) {
        Application application = applicationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Application", id));

        ApplicationSummaryResponse summary = new ApplicationSummaryResponse();
        summary.setApplicationId(application.getId());
        summary.setApplicantName(application.getApplicant().getName());
        summary.setProductName(application.getProductName());
        summary.setApplicationStatus(application.getStatus());
        summary.setPayment(fetchPaymentInfo(id));
        summary.setReview(fetchReviewInfo(id));
        return summary;
    }

    private ApplicationSummaryResponse.PaymentInfo fetchPaymentInfo(Long applicationId) {
        try {
            String url = paymentUrl + "/api/payments?applicationId=" + applicationId;
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                url, HttpMethod.GET, null,
                new ParameterizedTypeReference<List<Map<String, Object>>>() {});
            List<Map<String, Object>> payments = response.getBody();
            if (payments == null || payments.isEmpty()) return null;
            Map<String, Object> p = payments.get(0);
            return new ApplicationSummaryResponse.PaymentInfo(
                ((Number) p.get("id")).longValue(),
                ((Number) p.get("amount")).doubleValue(),
                (String) p.get("status"),
                (String) p.get("remarks")
            );
        } catch (RestClientException e) {
            System.err.println("Payment module unreachable: " + e.getMessage());
            return null;
        }
    }

    private ApplicationSummaryResponse.ReviewInfo fetchReviewInfo(Long applicationId) {
        try {
            String url = ogaUrl + "/api/reviews?applicationId=" + applicationId;
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                url, HttpMethod.GET, null,
                new ParameterizedTypeReference<List<Map<String, Object>>>() {});
            List<Map<String, Object>> reviews = response.getBody();
            if (reviews == null || reviews.isEmpty()) return null;
            Map<String, Object> r = reviews.get(0);
            return new ApplicationSummaryResponse.ReviewInfo(
                ((Number) r.get("id")).longValue(),
                (String) r.get("status"),
                (String) r.get("reviewerName"),
                (String) r.get("remarks")
            );
        } catch (RestClientException e) {
            System.err.println("OGA module unreachable: " + e.getMessage());
            return null;
        }
    }

    // ─────────────────────────────────────────────────────────
    // Internal inter-module calls
    // ─────────────────────────────────────────────────────────
    private void createPaymentInPaymentModule(Long applicationId) {
        try {
            PaymentRequest paymentRequest = new PaymentRequest(applicationId, 100.0);
            restTemplate.postForObject(paymentUrl + "/api/payments", paymentRequest, Object.class);
            System.out.println("Payment created for application: " + applicationId);
        } catch (Exception e) {
            System.err.println("Failed to create payment: " + e.getMessage());
        }
    }

    private void createReviewInOgaModule(Long applicationId) {
        try {
            ReviewRequest reviewRequest = new ReviewRequest(applicationId);
            restTemplate.postForObject(ogaUrl + "/api/reviews", reviewRequest, Object.class);
            System.out.println("Review created for application: " + applicationId);
        } catch (Exception e) {
            System.err.println("Failed to create review: " + e.getMessage());
        }
    }
}
