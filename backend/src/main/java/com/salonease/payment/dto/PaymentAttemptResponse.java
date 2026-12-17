package com.salonease.payment.dto;

import com.salonease.booking.entity.BookingStatus;
import com.salonease.payment.entity.PaymentAttempt;
import com.salonease.payment.entity.PaymentAttemptStatus;
import com.salonease.payment.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentAttemptResponse(
        Long id,
        Long bookingId,
        String bookingReference,
        BookingStatus bookingStatus,
        PaymentStatus bookingPaymentStatus,
        String attemptReference,
        String merchantUpiId,
        String merchantDisplayName,
        BigDecimal expectedAmount,
        String upiUri,
        String qrCodeDataUrl,
        String paymentInstructions,
        String transactionReference,
        Instant customerPaidAt,
        Instant submittedAt,
        Instant expiresAt,
        PaymentAttemptStatus status,
        boolean hasEvidence
) {
    public static PaymentAttemptResponse from(PaymentAttempt attempt,
                                              String qrCodeDataUrl,
                                              String instructions) {
        return new PaymentAttemptResponse(
                attempt.getId(),
                attempt.getBooking().getId(),
                attempt.getBooking().getBookingReference(),
                attempt.getBooking().getStatus(),
                attempt.getBooking().getPaymentStatus(),
                attempt.getAttemptReference(),
                attempt.getMerchantUpiIdSnapshot(),
                attempt.getMerchantNameSnapshot(),
                attempt.getExpectedAmount(),
                attempt.getUpiUri(),
                qrCodeDataUrl,
                instructions,
                attempt.getTransactionReference(),
                attempt.getCustomerPaidAt(),
                attempt.getSubmittedAt(),
                attempt.getExpiresAt(),
                attempt.getStatus(),
                attempt.getEvidencePath() != null && !attempt.getEvidencePath().isBlank()
        );
    }
}
