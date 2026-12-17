package com.salonease.payment.dto;

import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.entity.BookingType;
import com.salonease.payment.entity.PaymentAttempt;
import com.salonease.payment.entity.PaymentAttemptStatus;
import com.salonease.payment.entity.PaymentAuditLog;
import com.salonease.payment.entity.PaymentVerification;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AdminPaymentDetailResponse(
        Long paymentAttemptId,
        String attemptReference,
        PaymentAttemptStatus attemptStatus,
        Long bookingId,
        String bookingReference,
        BookingStatus bookingStatus,
        BookingType bookingType,
        Instant appointmentStart,
        Instant appointmentEnd,
        String customerName,
        String customerEmail,
        String customerPhone,
        String stylistName,
        List<String> serviceNames,
        BigDecimal totalAmount,
        BigDecimal expectedAmount,
        String merchantUpiId,
        String transactionReference,
        Instant customerPaidAt,
        Instant submittedAt,
        Instant expiresAt,
        boolean hasEvidence,
        boolean overdueReview,
        VerificationDto verification,
        List<AuditItem> auditLogs
) {
    public record VerificationDto(
            Long id,
            String decision,
            BigDecimal actualCreditedAmount,
            String verificationNotes,
            String rejectionReason,
            String verifiedByName,
            Instant verifiedAt
    ) {
    }

    public record AuditItem(
            Long id,
            String action,
            String details,
            Long actorId,
            Instant createdAt
    ) {
    }

    public static AdminPaymentDetailResponse from(PaymentAttempt attempt,
                                                  boolean overdueReview,
                                                  PaymentVerification verification,
                                                  List<PaymentAuditLog> logs) {
        var b = attempt.getBooking();
        VerificationDto vDto = verification == null ? null : new VerificationDto(
                verification.getId(),
                verification.getDecision().name(),
                verification.getActualCreditedAmount(),
                verification.getVerificationNotes(),
                verification.getRejectionReason(),
                verification.getAdmin().getFullName(),
                verification.getVerifiedAt()
        );
        List<AuditItem> auditItems = logs.stream()
                .map(l -> new AuditItem(l.getId(), l.getAction(), l.getDetails(), l.getActorId(), l.getCreatedAt()))
                .toList();

        return new AdminPaymentDetailResponse(
                attempt.getId(),
                attempt.getAttemptReference(),
                attempt.getStatus(),
                b.getId(),
                b.getBookingReference(),
                b.getStatus(),
                b.getBookingType(),
                b.getAppointmentStart(),
                b.getAppointmentEnd(),
                b.getCustomer().getFullName(),
                b.getCustomer().getEmail(),
                b.getCustomer().getPhone(),
                b.getStylist().getDisplayName(),
                b.getServices().stream().map(s -> s.getServiceNameSnapshot()).toList(),
                b.getTotalAmount(),
                attempt.getExpectedAmount(),
                attempt.getMerchantUpiIdSnapshot(),
                attempt.getTransactionReference(),
                attempt.getCustomerPaidAt(),
                attempt.getSubmittedAt(),
                attempt.getExpiresAt(),
                attempt.getEvidencePath() != null && !attempt.getEvidencePath().isBlank(),
                overdueReview,
                vDto,
                auditItems
        );
    }
}
