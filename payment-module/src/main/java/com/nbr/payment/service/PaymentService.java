package com.nbr.payment.service;

import com.nbr.payment.dto.CompletePaymentRequest;
import com.nbr.payment.dto.PaymentRequest;
import com.nbr.payment.dto.PaymentStatsResponse;
import com.nbr.payment.entity.Payment;
import com.nbr.payment.entity.Payment.PaymentStatus;
import com.nbr.payment.exception.EntityNotFoundException;
import com.nbr.payment.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

// CHANGED (Task 2):  RuntimeException → EntityNotFoundException.
// CHANGED (Task 6):  getAllPayments(applicationId) and getPaymentById() added.
// CHANGED (Task 7):  completePayment() now accepts CompletePaymentRequest for remarks.
// CHANGED (Task 11): getStats() added.
@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final RestTemplate restTemplate;
    private final String lpcoUrl;

    @Autowired
    public PaymentService(PaymentRepository paymentRepository,
                          RestTemplate restTemplate,
                          @Value("${lpco.url}") String lpcoUrl) {
        this.paymentRepository = paymentRepository;
        this.restTemplate = restTemplate;
        this.lpcoUrl = lpcoUrl;
    }

    public Payment createPayment(PaymentRequest request) {
        Payment payment = new Payment();
        payment.setApplicationId(request.getApplicationId());
        payment.setAmount(request.getAmount());
        payment.setStatus(PaymentStatus.PENDING);
        return paymentRepository.save(payment);
    }

    // Task 6
    public List<Payment> getAllPayments(Long applicationId) {
        if (applicationId != null) {
            return paymentRepository.findByApplicationId(applicationId);
        }
        return paymentRepository.findAll();
    }

    // Task 6
    public Payment getPaymentById(Long id) {
        return paymentRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Payment", id));
    }

    // Task 7: optional remarks body; request may be null when body omitted
    public Payment completePayment(Long id, CompletePaymentRequest request) {
        Payment payment = paymentRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Payment", id));
        payment.setStatus(PaymentStatus.COMPLETED);
        if (request != null && request.getRemarks() != null) {
            payment.setRemarks(request.getRemarks());
        }
        Payment saved = paymentRepository.save(payment);
        notifyLpcoModule(saved.getApplicationId());
        return saved;
    }

    // Task 11-B
    public PaymentStatsResponse getStats() {
        Double total = paymentRepository.sumCompletedPayments();
        return new PaymentStatsResponse(total != null ? total : 0.0);
    }

    private void notifyLpcoModule(Long applicationId) {
        try {
            String url = lpcoUrl + "/api/applications/" + applicationId + "/paid";
            restTemplate.put(url, null);
            System.out.println("Notified LPCO module for application: " + applicationId);
        } catch (Exception e) {
            System.err.println("Failed to notify LPCO module: " + e.getMessage());
        }
    }
}
