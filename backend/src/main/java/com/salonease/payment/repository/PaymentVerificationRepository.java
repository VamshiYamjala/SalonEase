package com.salonease.payment.repository;

import com.salonease.payment.entity.PaymentVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentVerificationRepository extends JpaRepository<PaymentVerification, Long> {
    Optional<PaymentVerification> findByPaymentAttemptId(Long paymentAttemptId);
}
