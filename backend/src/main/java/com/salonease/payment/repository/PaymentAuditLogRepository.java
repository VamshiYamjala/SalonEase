package com.salonease.payment.repository;

import com.salonease.payment.entity.PaymentAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentAuditLogRepository extends JpaRepository<PaymentAuditLog, Long> {
    List<PaymentAuditLog> findAllByBookingIdOrderByCreatedAtAsc(Long bookingId);

    List<PaymentAuditLog> findAllByPaymentAttemptIdOrderByCreatedAtAsc(Long paymentAttemptId);
}
