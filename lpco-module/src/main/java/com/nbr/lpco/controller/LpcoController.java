package com.nbr.lpco.controller;

import com.nbr.lpco.dto.*;
import com.nbr.lpco.entity.ApplicationStatus;
import com.nbr.lpco.service.LpcoService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

// CHANGED (Task 1):  @Valid added to createApplication.
// CHANGED (Task 3.5):PATCH /{id} endpoint added.
// CHANGED (Task 5):  GET all / filter by query param / filter by path variable endpoints added.
//                    updateToApproved changed from Map<String,String> → StatusUpdateRequest.
// CHANGED (Task 9):  All return types Application → ApplicationResponse.
// CHANGED (Task 11): GET /search endpoint added.
// CHANGED (Task 12): Pagination support via Pageable on GET endpoints.
// CHANGED (Task 13): DELETE /{id} cancel endpoint added.
// CHANGED (Task 14): GET /{id}/summary endpoint added.
@RestController
@RequestMapping("/api/applications")
@Validated
public class LpcoController {

    private final LpcoService lpcoService;

    @Autowired
    public LpcoController(LpcoService lpcoService) {
        this.lpcoService = lpcoService;
    }

    // Task 1 + Task 9: @Valid, returns ApplicationResponse
    @PostMapping
    public ResponseEntity<ApplicationResponse> createApplication(
            @Valid @RequestBody ApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lpcoService.createApplication(request));
    }

    // Task 9
    @GetMapping("/{id}")
    public ResponseEntity<ApplicationResponse> getApplication(@PathVariable Long id) {
        return ResponseEntity.ok(lpcoService.getApplication(id));
    }

    // Task 5 + Task 12: GET all with optional status filter + pagination
    @GetMapping
    public ResponseEntity<Page<ApplicationResponse>> getAllApplications(
            @RequestParam(required = false) ApplicationStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(lpcoService.getAllApplications(status, pageable));
    }

    // Task 5: query-param style filter (explicit /filter path to avoid ambiguity with /{id})
    @GetMapping("/filter")
    public ResponseEntity<Page<ApplicationResponse>> getApplicationsByParam(
            @RequestParam(required = false) ApplicationStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(lpcoService.getAllApplications(status, pageable));
    }

    // Task 5 + Task 12: path-variable style filter with pagination
    @GetMapping("/status/{status}")
    public ResponseEntity<Page<ApplicationResponse>> getApplicationsByPath(
            @PathVariable ApplicationStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(lpcoService.getAllApplications(status, pageable));
    }

    // Task 11-A: keyword search
    @GetMapping("/search")
    public ResponseEntity<List<ApplicationResponse>> searchApplications(
            @RequestParam @NotBlank String keyword) {
        return ResponseEntity.ok(lpcoService.searchByKeyword(keyword));
    }

    // Task 9 Bonus: filter by applicant email
    @GetMapping("/by-email")
    public ResponseEntity<List<ApplicationResponse>> getByEmail(
            @RequestParam String email) {
        return ResponseEntity.ok(lpcoService.getByApplicantEmail(email));
    }

    // Task 3.5: PATCH — update productName while PENDING
    @PatchMapping("/{id}")
    public ResponseEntity<ApplicationResponse> updateApplication(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationUpdateRequest request) {
        return ResponseEntity.ok(lpcoService.updateApplication(id, request));
    }

    // Called by Payment module
    @PutMapping("/{id}/paid")
    public ResponseEntity<ApplicationResponse> updateToPaid(@PathVariable Long id) {
        return ResponseEntity.ok(lpcoService.updateToPaid(id));
    }

    // Task 5: uses StatusUpdateRequest (enum) instead of Map<String,String>
    @PutMapping("/{id}/approved")
    public ResponseEntity<ApplicationResponse> updateToApproved(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request) {
        return ResponseEntity.ok(lpcoService.updateToApproved(id, request.getStatus()));
    }

    // Task 13: cancel — DELETE verb, returns 200 with updated record
    @DeleteMapping("/{id}")
    public ResponseEntity<ApplicationResponse> cancelApplication(@PathVariable Long id) {
        return ResponseEntity.ok(lpcoService.cancelApplication(id));
    }

    // Task 14: cross-module summary
    @GetMapping("/{id}/summary")
    public ResponseEntity<ApplicationSummaryResponse> getApplicationSummary(@PathVariable Long id) {
        return ResponseEntity.ok(lpcoService.getApplicationSummary(id));
    }
}
