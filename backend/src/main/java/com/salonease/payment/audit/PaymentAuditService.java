package com.salonease.payment.audit;

import com.salonease.payment.entity.PaymentAuditLog;
import com.salonease.payment.repository.PaymentAuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class PaymentAuditService {

    private final PaymentAuditLogRepository auditLogRepository;

    public PaymentAuditService(PaymentAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(Long bookingId, Long attemptId, Long paymentId, Long actorId, String action, String details) {
        PaymentAuditLog entry = new PaymentAuditLog();
        entry.setBookingId(bookingId);
        entry.setPaymentAttemptId(attemptId);
        entry.setPaymentId(paymentId);
        entry.setActorId(actorId);
        entry.setAction(action);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }
}
