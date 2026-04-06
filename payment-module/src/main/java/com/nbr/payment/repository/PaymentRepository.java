package com.nbr.payment.repository;

import com.nbr.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

// CHANGED (Task 6):  Added findByApplicationId for GET /payments?applicationId=.
// CHANGED (Task 11): Added sumCompletedPayments JPQL query and findByAmountGreaterThan.
@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Task 6
    List<Payment> findByApplicationId(Long applicationId);

    // Task 11-B: SUM of completed payment amounts (returns null when no completed payments exist)
    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.status = com.nbr.payment.entity.Payment.PaymentStatus.COMPLETED")
    Double sumCompletedPayments();

    // Task 11-B
    List<Payment> findByAmountGreaterThan(Double amount);
}
