package com.nbr.payment.controller;

import com.nbr.payment.dto.CompletePaymentRequest;
import com.nbr.payment.dto.PaymentRequest;
import com.nbr.payment.dto.PaymentStatsResponse;
import com.nbr.payment.entity.Payment;
import com.nbr.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// CHANGED (Task 1):  @Valid added to createPayment.
// CHANGED (Task 6):  GET /payments and GET /payments/{id} endpoints added.
// CHANGED (Task 7):  completePayment accepts optional CompletePaymentRequest body.
// CHANGED (Task 11): GET /payments/stats endpoint added.
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @Autowired
    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Task 1: @Valid added
    @PostMapping
    public ResponseEntity<Payment> createPayment(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(paymentService.createPayment(request));
    }

    // Task 6: Get all payments, with optional applicationId filter
    @GetMapping
    public ResponseEntity<List<Payment>> getAllPayments(
            @RequestParam(required = false) Long applicationId) {
        return ResponseEntity.ok(paymentService.getAllPayments(applicationId));
    }

    // Task 6: Get single payment by ID
    @GetMapping("/{id}")
    public ResponseEntity<Payment> getPaymentById(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }

    // Task 11-B: Payment stats (total completed amount)
    @GetMapping("/stats")
    public ResponseEntity<PaymentStatsResponse> getStats() {
        return ResponseEntity.ok(paymentService.getStats());
    }

    // Task 7: optional request body for remarks
    @PutMapping("/{id}/complete")
    public ResponseEntity<Payment> completePayment(
            @PathVariable Long id,
            @RequestBody(required = false) CompletePaymentRequest request) {
        return ResponseEntity.ok(paymentService.completePayment(id, request));
    }
}
